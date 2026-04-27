package pharmalink.app.features.notifications.service;

import java.util.List;
import java.util.Comparator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.domain.comptes.model.Utilisateur;
import pharmalink.app.domain.notifications.model.NotificationPatient;
import pharmalink.app.domain.notifications.model.NotificationUtilisateur;
import pharmalink.app.domain.notifications.repository.NotificationPatientRepository;
import pharmalink.app.domain.notifications.repository.NotificationUtilisateurRepository;
import pharmalink.app.features.notifications.dto.NotificationResponse;
import pharmalink.app.features.notifications.mapper.NotificationMapper;
import pharmalink.app.security.CurrentUserService;

@Service
@RequiredArgsConstructor
// Implements notification retrieval and read-marking logic.
public class NotificationServiceImpl implements NotificationService {

    private final CurrentUserService currentUserService;
    private final NotificationPatientRepository notificationRepository;
    private final NotificationUtilisateurRepository userNotificationRepository;
    private final NotificationMapper notificationMapper;

    @Override
    @Transactional(readOnly = true)
    // Lists notifications for authenticated accounts.
    public List<NotificationResponse> getNotifications() {
        Utilisateur authenticatedUser = currentUserService.getAuthenticatedUser();

        List<NotificationResponse> accountNotifications = userNotificationRepository
            .findByUtilisateurIdOrderByCreatedAtDesc(authenticatedUser.getId())
            .stream()
            .map(notificationMapper::toResponse)
            .toList();

        if (authenticatedUser instanceof Patient patient) {
            List<NotificationResponse> patientNotifications = notificationRepository
                .findByPatientIdOrderByCreatedAtDesc(patient.getId())
                .stream()
                .map(notificationMapper::toResponse)
                .toList();

            return java.util.stream.Stream.concat(accountNotifications.stream(), patientNotifications.stream())
                .sorted(Comparator.comparing(NotificationResponse::getCreatedAt).reversed())
                .toList();
        }

        return accountNotifications;
    }

    @Override
    @Transactional
// Marks a notification as read after ownership validation.
    public NotificationResponse markAsRead(String notificationId) {
        Utilisateur authenticatedUser = currentUserService.getAuthenticatedUser();
        Long parsedId = parseIdentifier(notificationId, "id");

        NotificationUtilisateur accountNotification = userNotificationRepository
                .findByIdAndUtilisateurId(parsedId, authenticatedUser.getId())
                .orElse(null);

        if (accountNotification != null) {
            accountNotification.setRead(true);
            NotificationUtilisateur savedNotification = userNotificationRepository.save(accountNotification);
            return notificationMapper.toResponse(savedNotification);
        }

        if (authenticatedUser instanceof Patient patient) {
            NotificationPatient patientNotification = notificationRepository
                    .findByIdAndPatientId(parsedId, patient.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Notification not found with id: " + notificationId));

            patientNotification.setRead(true);
            NotificationPatient savedNotification = notificationRepository.save(patientNotification);
            return notificationMapper.toResponse(savedNotification);
        }

        throw new ResourceNotFoundException("Notification not found with id: " + notificationId);
    }

    @Override
    @Transactional
    public List<NotificationResponse> markAllAsRead() {
        Utilisateur authenticatedUser = currentUserService.getAuthenticatedUser();

        List<NotificationUtilisateur> accountNotifications = userNotificationRepository
                .findByUtilisateurIdOrderByCreatedAtDesc(authenticatedUser.getId());
        accountNotifications.forEach((notification) -> notification.setRead(true));
        userNotificationRepository.saveAll(accountNotifications);

        if (authenticatedUser instanceof Patient patient) {
            List<NotificationPatient> patientNotifications = notificationRepository
                    .findByPatientIdOrderByCreatedAtDesc(patient.getId());
            patientNotifications.forEach((notification) -> notification.setRead(true));
            notificationRepository.saveAll(patientNotifications);
        }

        return getNotifications();
    }

    @Override
    @Transactional
    public List<NotificationResponse> deleteNotification(String notificationId) {
        Utilisateur authenticatedUser = currentUserService.getAuthenticatedUser();
        Long parsedId = parseIdentifier(notificationId, "id");

        NotificationUtilisateur accountNotification = userNotificationRepository
                .findByIdAndUtilisateurId(parsedId, authenticatedUser.getId())
                .orElse(null);

        if (accountNotification != null) {
            userNotificationRepository.delete(accountNotification);
            return getNotifications();
        }

        if (authenticatedUser instanceof Patient patient) {
            NotificationPatient patientNotification = notificationRepository
                    .findByIdAndPatientId(parsedId, patient.getId())
                    .orElse(null);

            if (patientNotification != null) {
                notificationRepository.delete(patientNotification);
                return getNotifications();
            }
        }

        throw new ResourceNotFoundException("Notification not found with id: " + notificationId);
    }

// Parses one numeric identifier from a string path variable.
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
}
