package pharmalink.app.features.reservations.service;

import java.util.EnumSet;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.common.exception.UnauthorizedException;
import pharmalink.app.domain.comptes.model.Assistant;
import pharmalink.app.domain.comptes.model.EmployePharmacie;
import pharmalink.app.domain.medicaments.model.Medicament;
import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.domain.comptes.model.PermissionAssistant;
import pharmalink.app.domain.comptes.model.Role;
import pharmalink.app.domain.comptes.model.Utilisateur;
import pharmalink.app.domain.medicaments.repository.MedicamentRepository;
import pharmalink.app.domain.notifications.model.TypeNotification;
import pharmalink.app.domain.notifications.model.NotificationPatient;
import pharmalink.app.domain.notifications.repository.NotificationPatientRepository;
import pharmalink.app.domain.ordonnances.model.Ordonnance;
import pharmalink.app.domain.ordonnances.model.StatutOrdonnance;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.domain.pharmacies.repository.PharmacieRepository;
import pharmalink.app.domain.reservations.model.Reservation;
import pharmalink.app.domain.reservations.model.LigneReservation;
import pharmalink.app.domain.reservations.model.StatutReservation;
import pharmalink.app.domain.reservations.repository.ReservationRepository;
import pharmalink.app.features.reservations.dto.CreerReservationMedicamentRequest;
import pharmalink.app.features.reservations.dto.CreerReservationRequest;
import pharmalink.app.features.reservations.dto.ReservationResponse;
import pharmalink.app.features.reservations.dto.MettreAJourStatutReservationRequest;
import pharmalink.app.features.reservations.mapper.ReservationMapper;
import pharmalink.app.security.CurrentUserService;

@Service
@RequiredArgsConstructor
// Implements reservation lifecycle operations with role-based access.
public class ReservationServiceImpl implements ReservationService {

    private static final EnumSet<StatutReservation> PATIENT_ALLOWED_STATUSES =
            EnumSet.of(StatutReservation.CANCELLED);
    private static final EnumSet<StatutReservation> PATIENT_CANCELLABLE_STATUSES =
            EnumSet.of(StatutReservation.PENDING, StatutReservation.CONFIRMED);
    private static final EnumSet<StatutReservation> STAFF_ALLOWED_STATUSES =
            EnumSet.of(
                    StatutReservation.CONFIRMED,
                    StatutReservation.REFUSED,
                    StatutReservation.EXPIRED,
                    StatutReservation.RETRIEVED
            );

    private final ReservationRepository reservationRepository;
    private final PharmacieRepository pharmacieRepository;
    private final MedicamentRepository medicationRepository;
    private final ReservationMapper reservationMapper;
    private final CurrentUserService currentUserService;
    private final NotificationPatientRepository notificationRepository;

    @Override
    @Transactional
// Creates a reservation using pharmacy and medication payload data.
    public ReservationResponse createReservation(CreerReservationRequest request) {
        Utilisateur authenticatedUser = currentUserService.getAuthenticatedUser();
        Patient patient = requirePatient(authenticatedUser);

        Long pharmacyId = parseIdentifier(request.getPharmacyId(), "pharmacyId");
        Pharmacie pharmacie = pharmacieRepository.findById(pharmacyId)
                .orElseThrow(() -> new ResourceNotFoundException("Pharmacy not found with id: " + request.getPharmacyId()));

        Reservation reservation = new Reservation();
        reservation.setPatient(patient);
        reservation.setPharmacie(pharmacie);
        boolean hasOrdonnance = Boolean.TRUE.equals(request.getHasOrdonnance());
        reservation.setHasOrdonnance(hasOrdonnance);
        reservation.setStatus(StatutReservation.PENDING);

        String ordonnanceImageUrl = normalizeToNull(request.getOrdonnanceImageUrl());
        validateOrdonnancePayload(hasOrdonnance, ordonnanceImageUrl);

        for (CreerReservationMedicamentRequest medicationRequest : request.getMedicaments()) {
            Long medicationId = parseIdentifier(medicationRequest.getMedicamentId(), "medications[].medicationId");
            Medicament medication = medicationRepository.findById(medicationId)
                    .orElseThrow(() -> new ResourceNotFoundException("Medicament not found with id: " + medicationRequest.getMedicamentId()));

            LigneReservation item = new LigneReservation();
            item.setMedicament(medication);
            item.setQuantity(medicationRequest.getQuantity());

            reservation.addItem(item);
        }

        if (hasOrdonnance) {
            Ordonnance ordonnance = new Ordonnance();
            ordonnance.setPatient(patient);
            ordonnance.setImageUrl(ordonnanceImageUrl);
            ordonnance.setStatus(StatutOrdonnance.UPLOADED);
            ordonnance.setReservation(reservation);
            reservation.setOrdonnance(ordonnance);
        }

        Reservation savedReservation = reservationRepository.save(reservation);
        createNotification(
            patient,
                savedReservation.getId(),
                "réservation créée",
                "Votre réservation #" + savedReservation.getId() + " est en attente de confirmation."
        );

        return reservationMapper.toResponse(savedReservation);
    }

    @Override
    @Transactional(readOnly = true)
// Returns all reservations that belong to the authenticated patient.
    public List<ReservationResponse> getReservations() {
        Utilisateur authenticatedUser = currentUserService.getAuthenticatedUser();
        Role role = authenticatedUser.getRole();

        List<Reservation> reservations = switch (role) {
            case PATIENT -> reservationRepository.findAllByPatientIdWithDetails(requirePatient(authenticatedUser).getId());
            case PHARMACIEN, ASSISTANT -> {
                requireAssistantPermissionIfNeeded(authenticatedUser, PermissionAssistant.RESERVATIONS);
                yield reservationRepository.findAllByPharmacieIdWithDetails(resolvePharmacieId(authenticatedUser));
            }
            default -> throw new UnauthorizedException("Current role is not allowed to list reservations.");
        };

        return reservations
                .stream()
                .map(reservationMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
// Returns one reservation by id after patient ownership verification.
    public ReservationResponse getReservationById(String reservationId) {
        Utilisateur authenticatedUser = currentUserService.getAuthenticatedUser();
        Long parsedReservationId = parseIdentifier(reservationId, "reservationId");

        Reservation reservation = findAccessibleReservation(parsedReservationId, authenticatedUser, reservationId);

        return reservationMapper.toResponse(reservation);
    }

    @Override
    @Transactional
// Updates reservation status according to frontend patch payload.
    public ReservationResponse updateStatutReservation(String reservationId, MettreAJourStatutReservationRequest request) {
        Utilisateur authenticatedUser = currentUserService.getAuthenticatedUser();
        Long parsedReservationId = parseIdentifier(reservationId, "reservationId");

        Reservation reservation = findAccessibleReservation(parsedReservationId, authenticatedUser, reservationId);
        StatutReservation newStatus = StatutReservation.fromApiValue(request.getStatus());

        validateStatusUpdate(authenticatedUser.getRole(), reservation, newStatus);

        reservation.setStatus(newStatus);

        Reservation updatedReservation = reservationRepository.save(reservation);

        boolean isCancelled = newStatus == StatutReservation.CANCELLED;
        String notificationTitle = isCancelled ? "réservation annulée" : "statut de réservation mis à jour";
        String notificationMessage = isCancelled
            ? "Votre réservation #" + updatedReservation.getId() + " a été annulée."
            : "Le statut de votre réservation #" + updatedReservation.getId() + " est maintenant "
                + toFrenchStatusLabel(newStatus) + ".";

        createNotification(
            updatedReservation.getPatient(),
                updatedReservation.getId(),
            notificationTitle,
            notificationMessage
        );

        return reservationMapper.toResponse(updatedReservation);
    }

// Applies role-based reservation status rules before persistence.
    private void validateStatusUpdate(Role role, Reservation reservation, StatutReservation newStatus) {
        if (role == Role.PATIENT) {
            validatePatientStatusUpdate(reservation, newStatus);
            return;
        }

        if (role == Role.PHARMACIEN || role == Role.ASSISTANT) {
            validateStaffStatusUpdate(newStatus);
            return;
        }

        throw new UnauthorizedException("Current role is not allowed to update reservation status.");
    }

// Allows patients to cancel only reservations that are still actionable.
    private void validatePatientStatusUpdate(Reservation reservation, StatutReservation newStatus) {
        if (!PATIENT_ALLOWED_STATUSES.contains(newStatus)) {
            throw new BadRequestException("Patients can only cancel their reservations.");
        }

        if (!PATIENT_CANCELLABLE_STATUSES.contains(reservation.getStatus())) {
            throw new BadRequestException("This reservation can no longer be cancelled by the patient.");
        }
    }

// Limits pharmacy staff to operational statuses handled by the pharmacy.
    private void validateStaffStatusUpdate(StatutReservation newStatus) {
        if (!STAFF_ALLOWED_STATUSES.contains(newStatus)) {
            throw new BadRequestException("Pharmacy staff cannot set this reservation status.");
        }
    }

// Parses and validates numeric identifiers from string request fields.
    private Long parseIdentifier(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException(fieldName + " is required");
        }

        try {
            return Long.valueOf(value.trim());
        } catch (NumberFormatException exception) {
            throw new BadRequestException(fieldName + " must be a valid numeric identifier");
        }
    }

// Resolves one reservation visible to current role and ownership scope.
    private Reservation findAccessibleReservation(Long reservationId, Utilisateur authenticatedUser, String rawReservationId) {
        Role role = authenticatedUser.getRole();

        return switch (role) {
            case PATIENT -> reservationRepository
                    .findByIdAndPatientIdWithDetails(reservationId, requirePatient(authenticatedUser).getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Reservation not found with id: " + rawReservationId));
            case PHARMACIEN, ASSISTANT -> {
                requireAssistantPermissionIfNeeded(authenticatedUser, PermissionAssistant.RESERVATIONS);
                yield reservationRepository
                        .findByIdAndPharmacieIdWithDetails(reservationId, resolvePharmacieId(authenticatedUser))
                        .orElseThrow(() -> new ResourceNotFoundException("Reservation not found with id: " + rawReservationId));
            }
            default -> throw new UnauthorizedException("Current role is not allowed to access reservation details.");
        };
    }

// Verifies user role and returns patient instance.
    private Patient requirePatient(Utilisateur authenticatedUser) {
        if (authenticatedUser.getRole() != Role.PATIENT || !(authenticatedUser instanceof Patient patient)) {
            throw new UnauthorizedException("Only patients can perform this operation.");
        }
        return patient;
    }

// Resolves the pharmacy identifier from authenticated pharmacy staff account.
    private Long resolvePharmacieId(Utilisateur authenticatedUser) {
        if (!(authenticatedUser instanceof EmployePharmacie employePharmacie)
                || employePharmacie.getPharmacie() == null
                || employePharmacie.getPharmacie().getId() == null) {
            throw new UnauthorizedException("A pharmacy-linked account is required for this operation.");
        }
        return employePharmacie.getPharmacie().getId();
    }

// Requires the matching assistant permission before shared pharmacy actions.
    private void requireAssistantPermissionIfNeeded(Utilisateur authenticatedUser, PermissionAssistant permission) {
        if (!(authenticatedUser instanceof Assistant assistant)
                || assistant.getPermissions().contains(permission)) {
            return;
        }

        throw new UnauthorizedException("Assistant permission is required for reservation management.");
    }

// Validates hasOrdonnance/imageUrl consistency for reservation creation.
    private void validateOrdonnancePayload(boolean hasOrdonnance, String ordonnanceImageUrl) {
        if (hasOrdonnance && ordonnanceImageUrl == null) {
            throw new BadRequestException("ordonnanceImageUrl is required when hasOrdonnance=true");
        }

        if (!hasOrdonnance && ordonnanceImageUrl != null) {
            throw new BadRequestException("ordonnanceImageUrl must be omitted when hasOrdonnance=false");
        }
    }

// Converts blank text payload values to null.
    private String normalizeToNull(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

// Persists a patient notification linked to reservation events.
    private void createNotification(Patient patient, Long reservationId, String title, String message) {

        NotificationPatient notification = new NotificationPatient();
        notification.setPatient(patient);
        notification.setType(TypeNotification.RESERVATION);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setRead(false);
        notification.setReservationId(reservationId);

        notificationRepository.save(notification);
    }

// Converts reservation status values to French labels for user-facing notifications.
    private String toFrenchStatusLabel(StatutReservation status) {
        return switch (status) {
            case PENDING -> "en attente";
            case CONFIRMED -> "confirmée";
            case REFUSED -> "refusée";
            case CANCELLED -> "annulée";
            case EXPIRED -> "expirée";
            case RETRIEVED -> "récupérée";
        };
    }
}


