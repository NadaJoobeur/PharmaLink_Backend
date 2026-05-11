package pharmalink.app.features.reclamations.service;

import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pharmalink.app.features.notifications.service.NotificationStreamAudienceResolver;
import pharmalink.app.features.notifications.service.NotificationStreamBroker;
import pharmalink.app.features.reclamations.dto.ReclamationResponse;
import pharmalink.app.features.reclamations.dto.ReclamationStreamPayload;

@Service
@RequiredArgsConstructor
// Diffuse les changements de reclamations vers le canal SSE utilisateur.
public class ReclamationStreamPublisher {

    private final NotificationStreamBroker notificationStreamBroker;
    private final NotificationStreamAudienceResolver audienceResolver;

    public void publishCreated(Long userId, ReclamationResponse reclamation, String actorName) {
        publish(userId, "reclamation-created", reclamation, actorName);
    }

    public void publishUpdated(Long userId, ReclamationResponse reclamation, String actorName) {
        publish(userId, "reclamation-updated", reclamation, actorName);
    }

    public void publishDeleted(Long userId, ReclamationResponse reclamation, String actorName) {
        publish(userId, "reclamation-deleted", reclamation, actorName);
    }

    private void publish(
            Long userId,
            String eventName,
            ReclamationResponse reclamation,
            String actorName
    ) {
        if (userId == null || reclamation == null) {
            return;
        }

        notificationStreamBroker.publish(
                audienceResolver.userChannel(userId),
                eventName,
                ReclamationStreamPayload.builder()
                        .event(eventName)
                        .reclamationId(reclamation.getId())
                        .actorName(actorName)
                        .reclamation(reclamation)
                        .sentAt(LocalDateTime.now())
                        .build()
        );
    }
}
