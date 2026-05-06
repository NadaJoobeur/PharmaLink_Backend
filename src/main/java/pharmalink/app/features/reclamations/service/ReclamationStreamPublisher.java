package pharmalink.app.features.reclamations.service;

import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.features.notifications.service.NotificationStreamAudienceResolver;
import pharmalink.app.features.notifications.service.NotificationStreamBroker;
import pharmalink.app.features.reclamations.dto.ReclamationResponse;
import pharmalink.app.features.reclamations.dto.ReclamationStreamPayload;

@Service
@RequiredArgsConstructor
// Diffuse les changements de reclamations vers le canal SSE pharmacie.
public class ReclamationStreamPublisher {

    private final NotificationStreamBroker notificationStreamBroker;
    private final NotificationStreamAudienceResolver audienceResolver;

    public void publishCreated(Pharmacie pharmacie, ReclamationResponse reclamation, String actorName) {
        publish(pharmacie, "reclamation-created", reclamation, actorName);
    }

    public void publishUpdated(Pharmacie pharmacie, ReclamationResponse reclamation, String actorName) {
        publish(pharmacie, "reclamation-updated", reclamation, actorName);
    }

    public void publishDeleted(Pharmacie pharmacie, ReclamationResponse reclamation, String actorName) {
        publish(pharmacie, "reclamation-deleted", reclamation, actorName);
    }

    private void publish(
            Pharmacie pharmacie,
            String eventName,
            ReclamationResponse reclamation,
            String actorName
    ) {
        if (pharmacie == null || pharmacie.getId() == null || reclamation == null) {
            return;
        }

        notificationStreamBroker.publish(
                audienceResolver.pharmacyChannel(pharmacie.getId()),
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
