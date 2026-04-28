package pharmalink.app.features.notifications.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.common.exception.UnauthorizedException;
import pharmalink.app.domain.comptes.model.EmployePharmacie;
import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.domain.comptes.model.Role;
import pharmalink.app.domain.comptes.model.Utilisateur;
import pharmalink.app.domain.notifications.model.NotificationPatient;
import pharmalink.app.domain.notifications.model.NotificationPharmacie;
import pharmalink.app.domain.notifications.repository.NotificationPatientRepository;
import pharmalink.app.domain.notifications.repository.NotificationPharmacieRepository;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.features.notifications.dto.NotificationResponse;
import pharmalink.app.features.notifications.mapper.NotificationMapper;
import pharmalink.app.security.CurrentUserService;

@Service
@RequiredArgsConstructor
// Implements notification use cases with role-based dispatch — patient or pharmacy staff.
public class NotificationServiceImpl implements NotificationService {

    private final CurrentUserService              currentUserService;
    private final NotificationPatientRepository   patientRepository;
    private final NotificationPharmacieRepository pharmacieRepository;
    private final NotificationMapper              notificationMapper;

    @Override
    @Transactional(readOnly = true)
// Dispatches notification retrieval by role — patient sees own, staff sees pharmacy's.
    public List<NotificationResponse> getNotifications() {
        Utilisateur user = currentUserService.getAuthenticatedUser();
        return switch (user.getRole()) {
            case PATIENT -> {
                Patient patient = requirePatient(user);
                yield patientRepository
                        .findByPatientIdOrderByCreatedAtDesc(patient.getId())
                        .stream().map(notificationMapper::toResponse).toList();
            }
            case PHARMACIEN, ASSISTANT -> {
                Pharmacie pharmacie = requirePharmacie(user);
                yield pharmacieRepository
                        .findByPharmacieIdOrderByCreatedAtDesc(pharmacie.getId())
                        .stream().map(notificationMapper::toResponseFromPharmacie).toList();
            }
            default -> throw new UnauthorizedException(
                    "Ce rôle n'est pas autorisé à accéder aux notifications.");
        };
    }

    @Override
    @Transactional
// Marks one notification as read after ownership verification by role.
    public NotificationResponse markAsRead(String notificationId) {
        Long id = parseIdentifier(notificationId, "id");
        Utilisateur user = currentUserService.getAuthenticatedUser();
        return switch (user.getRole()) {
            case PATIENT -> {
                Patient patient = requirePatient(user);
                NotificationPatient n = patientRepository
                        .findByIdAndPatientId(id, patient.getId())
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Notification introuvable : " + notificationId));
                n.setRead(true);
                yield notificationMapper.toResponse(patientRepository.save(n));
            }
            case PHARMACIEN, ASSISTANT -> {
                Pharmacie pharmacie = requirePharmacie(user);
                NotificationPharmacie n = pharmacieRepository
                        .findByIdAndPharmacieId(id, pharmacie.getId())
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Notification introuvable : " + notificationId));
                n.setRead(true);
                yield notificationMapper.toResponseFromPharmacie(pharmacieRepository.save(n));
            }
            default -> throw new UnauthorizedException(
                    "Ce rôle n'est pas autorisé à modifier les notifications.");
        };
    }

    @Override
    @Transactional
// Marks all unread notifications as read for the authenticated user scope.
    public void markAllRead() {
        Utilisateur user = currentUserService.getAuthenticatedUser();
        switch (user.getRole()) {
            case PATIENT -> {
                Patient patient = requirePatient(user);
                List<NotificationPatient> unread =
                        patientRepository.findByPatientIdAndReadFalse(patient.getId());
                unread.forEach(n -> n.setRead(true));
                patientRepository.saveAll(unread);
            }
            case PHARMACIEN, ASSISTANT -> {
                Pharmacie pharmacie = requirePharmacie(user);
                List<NotificationPharmacie> unread =
                        pharmacieRepository.findByPharmacieIdAndReadFalse(pharmacie.getId());
                unread.forEach(n -> n.setRead(true));
                pharmacieRepository.saveAll(unread);
            }
            default -> throw new UnauthorizedException(
                    "Ce rôle n'est pas autorisé à modifier les notifications.");
        }
    }

    @Override
    @Transactional
// Deletes one notification after ownership verification by role.
    public void delete(String notificationId) {
        Long id = parseIdentifier(notificationId, "id");
        Utilisateur user = currentUserService.getAuthenticatedUser();
        switch (user.getRole()) {
            case PATIENT -> {
                Patient patient = requirePatient(user);
                NotificationPatient n = patientRepository
                        .findByIdAndPatientId(id, patient.getId())
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Notification introuvable : " + notificationId));
                patientRepository.delete(n);
            }
            case PHARMACIEN, ASSISTANT -> {
                Pharmacie pharmacie = requirePharmacie(user);
                NotificationPharmacie n = pharmacieRepository
                        .findByIdAndPharmacieId(id, pharmacie.getId())
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Notification introuvable : " + notificationId));
                pharmacieRepository.delete(n);
            }
            default -> throw new UnauthorizedException(
                    "Ce rôle n'est pas autorisé à supprimer les notifications.");
        }
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

// Verifies user role and returns patient instance.
    private Patient requirePatient(Utilisateur user) {
        if (user.getRole() != Role.PATIENT || !(user instanceof Patient patient)) {
            throw new UnauthorizedException("Only patients can access these notifications.");
        }
        return patient;
    }

// Resolves pharmacy from an authenticated pharmacy staff member.
    private Pharmacie requirePharmacie(Utilisateur user) {
        if (!(user instanceof EmployePharmacie employe)) {
            throw new UnauthorizedException(
                    "Seul le personnel pharmacie peut accéder à ces notifications.");
        }
        return employe.getPharmacie();
    }

// Parses one numeric identifier from a string path variable.
    private Long parseIdentifier(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException(fieldName + " is required");
        }
        try {
            return Long.valueOf(value.trim());
        } catch (NumberFormatException e) {
            throw new BadRequestException(fieldName + " must be a valid numeric identifier");
        }
    }
}