package pharmalink.app.features.notifications.service;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.common.exception.UnauthorizedException;
import pharmalink.app.domain.comptes.model.EmployePharmacie;
import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.domain.comptes.model.Utilisateur;
import pharmalink.app.domain.notifications.model.NotificationPatient;
import pharmalink.app.domain.notifications.model.NotificationPharmacie;
import pharmalink.app.domain.notifications.model.NotificationUtilisateur;
import pharmalink.app.domain.notifications.repository.NotificationPatientRepository;
import pharmalink.app.domain.notifications.repository.NotificationPharmacieRepository;
import pharmalink.app.domain.notifications.repository.NotificationUtilisateurRepository;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.features.notifications.dto.NotificationResponse;
import pharmalink.app.features.notifications.mapper.NotificationMapper;
import pharmalink.app.security.CurrentUserService;

@Service
@RequiredArgsConstructor
// Implements notification use cases with role-based dispatch — patient, pharmacy staff, or any user.
public class NotificationServiceImpl implements NotificationService {

    private final CurrentUserService               currentUserService;
    private final NotificationPatientRepository    patientRepository;
    private final NotificationPharmacieRepository  pharmacieRepository;
    private final NotificationUtilisateurRepository userNotificationRepository;
    private final NotificationMapper               notificationMapper;

    @Override
    @Transactional(readOnly = true)
    // Dispatches notification retrieval by role — merges utilisateur notifs (réclamations) with role-specific notifs.
    public List<NotificationResponse> getNotifications() {
        Utilisateur user = currentUserService.getAuthenticatedUser();

        List<NotificationResponse> userNotifs = userNotificationRepository
                .findByUtilisateurIdOrderByCreatedAtDesc(user.getId())
                .stream().map(notificationMapper::toResponse).toList();

        return switch (user.getRole()) {
            case PATIENT -> {
                Patient patient = (Patient) user;
                List<NotificationResponse> patientNotifs = patientRepository
                        .findByPatientIdOrderByCreatedAtDesc(patient.getId())
                        .stream().map(notificationMapper::toResponse).toList();
                yield Stream.concat(patientNotifs.stream(), userNotifs.stream())
                        .sorted(Comparator.comparing(NotificationResponse::getCreatedAt).reversed())
                        .toList();
            }
            case PHARMACIEN, ASSISTANT -> {
                Pharmacie pharmacie = requirePharmacie(user);
                List<NotificationResponse> pharmacieNotifs = pharmacieRepository
                        .findByPharmacieIdOrderByCreatedAtDesc(pharmacie.getId())
                        .stream().map(notificationMapper::toResponseFromPharmacie).toList();
                yield Stream.concat(pharmacieNotifs.stream(), userNotifs.stream())
                        .sorted(Comparator.comparing(NotificationResponse::getCreatedAt).reversed())
                        .toList();
            }
            default -> throw new UnauthorizedException(
                    "Ce rôle n'est pas autorisé à accéder aux notifications.");
        };
    }

    @Override
    @Transactional
    // Checks utilisateur notifs first (réclamations), then dispatches by role for patient/pharmacy notifs.
    public NotificationResponse markAsRead(String notificationId) {
        Long id = parseIdentifier(notificationId, "id");
        Utilisateur user = currentUserService.getAuthenticatedUser();

        // NotificationUtilisateur couvre tous les rôles (réclamations)
        NotificationUtilisateur userNotif = userNotificationRepository
                .findByIdAndUtilisateurId(id, user.getId()).orElse(null);
        if (userNotif != null) {
            userNotif.setRead(true);
            return notificationMapper.toResponse(userNotificationRepository.save(userNotif));
        }

        return switch (user.getRole()) {
            case PATIENT -> {
                Patient patient = (Patient) user;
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
    // Marks all utilisateur notifs as read first, then role-specific notifs.
    public List<NotificationResponse> markAllAsRead() {
        Utilisateur user = currentUserService.getAuthenticatedUser();

        List<NotificationUtilisateur> userNotifs = userNotificationRepository
                .findByUtilisateurIdOrderByCreatedAtDesc(user.getId());
        userNotifs.forEach(n -> n.setRead(true));
        userNotificationRepository.saveAll(userNotifs);

        switch (user.getRole()) {
            case PATIENT -> {
                Patient patient = (Patient) user;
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

        return getNotifications();
    }

    @Override
    @Transactional
    // Checks utilisateur notifs first (réclamations), then dispatches by role.
    public List<NotificationResponse> deleteNotification(String notificationId) {
        Long id = parseIdentifier(notificationId, "id");
        Utilisateur user = currentUserService.getAuthenticatedUser();

        // NotificationUtilisateur couvre tous les rôles (réclamations)
        NotificationUtilisateur userNotif = userNotificationRepository
                .findByIdAndUtilisateurId(id, user.getId()).orElse(null);
        if (userNotif != null) {
            userNotificationRepository.delete(userNotif);
            return getNotifications();
        }

        switch (user.getRole()) {
            case PATIENT -> {
                Patient patient = (Patient) user;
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

        return getNotifications();
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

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