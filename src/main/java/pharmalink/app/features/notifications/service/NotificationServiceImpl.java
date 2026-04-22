package pharmalink.app.features.notifications.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.common.exception.UnauthorizedException;
import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.domain.comptes.model.Role;
import pharmalink.app.domain.comptes.model.Utilisateur;
import pharmalink.app.domain.notifications.model.NotificationPatient;
import pharmalink.app.domain.notifications.repository.NotificationPatientRepository;
import pharmalink.app.features.notifications.dto.NotificationResponse;
import pharmalink.app.features.notifications.mapper.NotificationMapper;
import pharmalink.app.features.shared.service.ProviderUtilisateurConnecte;

@Service
@RequiredArgsConstructor
// Implements notification retrieval and read-marking logic.
public class NotificationServiceImpl implements NotificationService {

    private final ProviderUtilisateurConnecte currentUserProvider;
    private final NotificationPatientRepository notificationRepository;
    private final NotificationMapper notificationMapper;

    @Override
    @Transactional(readOnly = true)
// Lists notifications for authenticated patient accounts.
    public List<NotificationResponse> getNotifications() {
        Patient patient = requirePatient(currentUserProvider.getAuthenticatedUser());

        return notificationRepository.findByPatientIdOrderByCreatedAtDesc(patient.getId())
                .stream()
                .map(notificationMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
// Marks a notification as read after ownership validation.
    public NotificationResponse markAsRead(String notificationId) {
        Patient patient = requirePatient(currentUserProvider.getAuthenticatedUser());
        Long parsedId = parseIdentifier(notificationId, "id");

        NotificationPatient notification = notificationRepository
                .findByIdAndPatientId(parsedId, patient.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with id: " + notificationId));

        notification.setRead(true);

        NotificationPatient savedNotification = notificationRepository.save(notification);
        return notificationMapper.toResponse(savedNotification);
    }

// Verifies user role and returns patient instance.
    private Patient requirePatient(Utilisateur authenticatedUser) {
        if (authenticatedUser.getRole() != Role.PATIENT || !(authenticatedUser instanceof Patient patient)) {
            throw new UnauthorizedException("Only patients can access notifications.");
        }
        return patient;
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