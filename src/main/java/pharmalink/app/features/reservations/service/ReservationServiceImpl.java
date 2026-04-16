package pharmalink.app.features.reservations.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.domain.medicaments.model.Medicament;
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
import pharmalink.app.features.shared.service.ProviderPatientConnecte;

@Service
@RequiredArgsConstructor
// Implements reservation lifecycle operations for patient users.
public class ReservationServiceImpl implements ReservationService {

    private final ReservationRepository reservationRepository;
    private final PharmacieRepository pharmacieRepository;
    private final MedicamentRepository medicationRepository;
    private final ReservationMapper reservationMapper;
    private final ProviderPatientConnecte currentPatientProvider;
    private final NotificationPatientRepository notificationRepository;

    @Override
    @Transactional
// Creates a reservation using pharmacy and medication payload data.
    public ReservationResponse createReservation(CreerReservationRequest request) {
        var patient = currentPatientProvider.getAuthenticatedPatient();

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
                patient.getId(),
                "Reservation created",
                "Your reservation #" + savedReservation.getId() + " is pending confirmation."
        );

        return reservationMapper.toResponse(savedReservation);
    }

    @Override
    @Transactional(readOnly = true)
// Returns all reservations that belong to the authenticated patient.
    public List<ReservationResponse> getReservations() {
        var patient = currentPatientProvider.getAuthenticatedPatient();

        return reservationRepository.findAllByPatientIdWithDetails(patient.getId())
                .stream()
                .map(reservationMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
// Returns one reservation by id after patient ownership verification.
    public ReservationResponse getReservationById(String reservationId) {
        var patient = currentPatientProvider.getAuthenticatedPatient();
        Long parsedReservationId = parseIdentifier(reservationId, "reservationId");

        Reservation reservation = reservationRepository
                .findByIdAndPatientIdWithDetails(parsedReservationId, patient.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found with id: " + reservationId));

        return reservationMapper.toResponse(reservation);
    }

    @Override
    @Transactional
// Updates reservation status according to frontend patch payload.
    public ReservationResponse updateStatutReservation(String reservationId, MettreAJourStatutReservationRequest request) {
        var patient = currentPatientProvider.getAuthenticatedPatient();
        Long parsedReservationId = parseIdentifier(reservationId, "reservationId");

        Reservation reservation = reservationRepository
                .findByIdAndPatientIdWithDetails(parsedReservationId, patient.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found with id: " + reservationId));

        StatutReservation newStatus = StatutReservation.fromApiValue(request.getStatus());
        reservation.setStatus(newStatus);

        Reservation updatedReservation = reservationRepository.save(reservation);

        createNotification(
                patient.getId(),
                "Reservation status updated",
                "Your reservation #" + updatedReservation.getId() + " status is now " + newStatus.toApiValue() + "."
        );

        return reservationMapper.toResponse(updatedReservation);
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
    private void createNotification(Long patientId, String title, String message) {
        var patient = currentPatientProvider.getAuthenticatedPatient();
        if (!patient.getId().equals(patientId)) {
            return;
        }

        NotificationPatient notification = new NotificationPatient();
        notification.setPatient(patient);
        notification.setType(TypeNotification.RESERVATION);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setRead(false);

        notificationRepository.save(notification);
    }
}


