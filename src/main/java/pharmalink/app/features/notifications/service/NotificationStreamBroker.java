package pharmalink.app.features.notifications.service;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import pharmalink.app.features.notifications.dto.NotificationStreamEvent;

@Service
@Slf4j
// Garde les connexions SSE et pousse les evenements.
public class NotificationStreamBroker {

    private static final long EMITTER_TIMEOUT_MS = 30L * 60L * 1000L;

    private final ConcurrentHashMap<String, SseEmitter> emittersById = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, CopyOnWriteArraySet<String>> emitterIdsByChannel =
            new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, CopyOnWriteArraySet<String>> channelsByEmitterId =
            new ConcurrentHashMap<>();

    // Ouvre un abonnement SSE sur une liste de canaux.
    public SseEmitter subscribe(List<String> channels) {
        String emitterId = UUID.randomUUID().toString();
        SseEmitter emitter = new SseEmitter(EMITTER_TIMEOUT_MS);
        Set<String> normalizedChannels = normalizeChannels(channels);

        emittersById.put(emitterId, emitter);
        channelsByEmitterId.put(emitterId, new CopyOnWriteArraySet<>(normalizedChannels));

        for (String channel : normalizedChannels) {
            emitterIdsByChannel
                    .computeIfAbsent(channel, ignored -> new CopyOnWriteArraySet<>())
                    .add(emitterId);
        }

        emitter.onCompletion(() -> removeEmitter(emitterId));
        emitter.onTimeout(() -> removeEmitter(emitterId));
        emitter.onError(error -> removeEmitter(emitterId));

        sendToEmitter(
                emitterId,
                emitter,
                "connected",
                NotificationStreamEvent.builder()
                        .event("connected")
                        .message("Flux notifications connecte.")
                        .sentAt(LocalDateTime.now())
                        .build()
        );

        return emitter;
    }

    // Publie un evenement sur un canal cible.
    public void publish(String channel, String eventName, Object payload) {
        CopyOnWriteArraySet<String> emitterIds = emitterIdsByChannel.get(channel);

        if (emitterIds == null || emitterIds.isEmpty()) {
            return;
        }

        for (String emitterId : emitterIds) {
            SseEmitter emitter = emittersById.get(emitterId);

            if (emitter == null) {
                removeEmitter(emitterId);
                continue;
            }

            sendToEmitter(emitterId, emitter, eventName, payload);
        }
    }

    // Envoie un heartbeat periodique pour garder le flux vivant.
    @Scheduled(fixedDelayString = "${app.notifications.sse.heartbeat-ms:25000}")
    public void sendHeartbeats() {
        NotificationStreamEvent payload = NotificationStreamEvent.builder()
                .event("heartbeat")
                .message("heartbeat")
                .sentAt(LocalDateTime.now())
                .build();

        for (String emitterId : emittersById.keySet()) {
            SseEmitter emitter = emittersById.get(emitterId);

            if (emitter == null) {
                removeEmitter(emitterId);
                continue;
            }

            sendToEmitter(emitterId, emitter, "heartbeat", payload);
        }
    }

    // Supprime une connexion et ses index.
    private void removeEmitter(String emitterId) {
        SseEmitter removedEmitter = emittersById.remove(emitterId);
        CopyOnWriteArraySet<String> channels = channelsByEmitterId.remove(emitterId);

        if (channels != null) {
            for (String channel : channels) {
                CopyOnWriteArraySet<String> emitterIds = emitterIdsByChannel.get(channel);

                if (emitterIds == null) {
                    continue;
                }

                emitterIds.remove(emitterId);

                if (emitterIds.isEmpty()) {
                    emitterIdsByChannel.remove(channel);
                }
            }
        }

        if (removedEmitter != null) {
            removedEmitter.complete();
        }
    }

    // Envoie un evenement SSE a une connexion.
    private void sendToEmitter(String emitterId, SseEmitter emitter, String eventName, Object payload) {
        try {
            emitter.send(SseEmitter.event()
                    .id(UUID.randomUUID().toString())
                    .name(eventName)
                    .data(payload));
        } catch (IOException | IllegalStateException exception) {
            log.debug("Fermeture d'un flux SSE notifications: {}", emitterId, exception);
            removeEmitter(emitterId);
        }
    }

    // Nettoie la liste des canaux demandee.
    private Set<String> normalizeChannels(List<String> channels) {
        LinkedHashSet<String> normalized = new LinkedHashSet<>();

        if (channels == null) {
            return normalized;
        }

        for (String channel : channels) {
            if (channel == null || channel.isBlank()) {
                continue;
            }

            normalized.add(channel.trim());
        }

        return normalized;
    }
}
