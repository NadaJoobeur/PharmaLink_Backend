package pharmalink.app.features.notifications.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import pharmalink.app.domain.comptes.model.Utilisateur;
import pharmalink.app.features.notifications.service.NotificationStreamAudienceResolver;
import pharmalink.app.features.notifications.service.NotificationStreamBroker;
import pharmalink.app.security.CurrentUserService;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
// Expose le flux SSE commun des notifications.
public class NotificationStreamController {

    private final CurrentUserService currentUserService;
    private final NotificationStreamAudienceResolver audienceResolver;
    private final NotificationStreamBroker notificationStreamBroker;

    @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    // Ouvre le flux SSE de l utilisateur authentifie.
    public SseEmitter streamNotifications() {
        Utilisateur user = currentUserService.getAuthenticatedUser();
        return notificationStreamBroker.subscribe(audienceResolver.resolveChannels(user));
    }
}
