package pharmalink.app.features.notifications.service;

import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.common.exception.UnauthorizedException;
import pharmalink.app.domain.comptes.model.Role;
import pharmalink.app.domain.comptes.model.Utilisateur;
import pharmalink.app.domain.comptes.repository.UtilisateurRepository;
import pharmalink.app.domain.notifications.model.PushSubscription;
import pharmalink.app.domain.notifications.repository.PushSubscriptionRepository;
import pharmalink.app.features.auth.dto.MessageResponse;
import pharmalink.app.features.notifications.dto.CreatePushSubscriptionRequest;
import pharmalink.app.features.notifications.dto.DeletePushSubscriptionRequest;
import pharmalink.app.features.notifications.dto.PushPreferencesResponse;
import pharmalink.app.features.notifications.dto.PushSubscriptionResponse;
import pharmalink.app.features.notifications.dto.UpdatePushPreferencesRequest;
import pharmalink.app.security.CurrentUserService;

@Service
@RequiredArgsConstructor
@Slf4j
// Persists push subscriptions for the authenticated user only.
public class PushSubscriptionServiceImpl implements PushSubscriptionService {

    private final PushSubscriptionRepository pushSubscriptionRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final CurrentUserService currentUserService;

    @Override
    @Transactional
    // Creates or refreshes one subscription attached to the current user.
    public PushSubscriptionResponse saveCurrentUserSubscription(CreatePushSubscriptionRequest request) {
        Utilisateur utilisateur = currentUserService.getAuthenticatedUser();
        Role role = requireSupportedRole(utilisateur.getRole());

        String endpoint = normalizeRequired(request.getEndpoint(), "endpoint");
        String p256dh = normalizeRequired(request.getP256dh(), "p256dh");
        String auth = normalizeRequired(request.getAuth(), "auth");
        String userAgent = normalizeOptional(request.getUserAgent());

        boolean existingSubscription = pushSubscriptionRepository.findByEndpoint(endpoint).isPresent();

        PushSubscription subscription = pushSubscriptionRepository.findByEndpoint(endpoint)
                .orElseGet(PushSubscription::new);

        subscription.setUtilisateur(utilisateur);
        subscription.setRole(role);
        subscription.setEndpoint(endpoint);
        subscription.setP256dh(p256dh);
        subscription.setAuth(auth);
        subscription.setEnabled(Boolean.TRUE);
        subscription.setUserAgent(userAgent);
        subscription.setLastSeenAt(LocalDateTime.now());

        PushSubscription savedSubscription = pushSubscriptionRepository.save(subscription);
        utilisateur.setPushNotificationsEnabled(Boolean.TRUE);
        utilisateur.setPushNotificationsPromptDismissed(Boolean.FALSE);
        utilisateurRepository.save(utilisateur);

        log.info(
                "Push subscription {} for userId={} role={} endpoint={}",
                existingSubscription ? "updated" : "created",
                utilisateur.getId(),
                role.name(),
                savedSubscription.getEndpoint()
        );

        return toResponse(savedSubscription);
    }

    @Override
    @Transactional(readOnly = true)
    // Returns subscriptions currently linked to the authenticated user.
    public List<PushSubscriptionResponse> getCurrentUserSubscriptions() {
        Utilisateur utilisateur = currentUserService.getAuthenticatedUser();
        requireSupportedRole(utilisateur.getRole());

        return pushSubscriptionRepository
                .findByUtilisateurIdOrderByLastSeenAtDescCreatedAtDesc(utilisateur.getId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    // Returns the persisted push preference state of the authenticated user.
    public PushPreferencesResponse getCurrentUserPreferences() {
        Utilisateur utilisateur = currentUserService.getAuthenticatedUser();
        requireSupportedRole(utilisateur.getRole());
        return toPreferencesResponse(utilisateur);
    }

    @Override
    @Transactional
    // Updates the persisted push preference state of the authenticated user.
    public PushPreferencesResponse updateCurrentUserPreferences(UpdatePushPreferencesRequest request) {
        Utilisateur utilisateur = currentUserService.getAuthenticatedUser();
        requireSupportedRole(utilisateur.getRole());

        if (request == null) {
            throw new BadRequestException("At least one push preference field is required");
        }

        boolean changed = false;

        if (request.getEnabled() != null) {
            utilisateur.setPushNotificationsEnabled(request.getEnabled());
            changed = true;
        }

        if (request.getPromptDismissed() != null) {
            utilisateur.setPushNotificationsPromptDismissed(request.getPromptDismissed());
            changed = true;
        }

        if (!changed) {
            throw new BadRequestException("At least one push preference field is required");
        }

        Utilisateur savedUser = utilisateurRepository.save(utilisateur);

        log.info(
                "Push preferences updated for userId={} role={} enabled={} promptDismissed={}",
                savedUser.getId(),
                savedUser.getRole().name(),
                savedUser.getPushNotificationsEnabled(),
                savedUser.getPushNotificationsPromptDismissed()
        );

        return toPreferencesResponse(savedUser);
    }

    @Override
    @Transactional
    // Disables one subscription owned by the authenticated user.
    public MessageResponse disableCurrentUserSubscription(DeletePushSubscriptionRequest request) {
        Utilisateur utilisateur = currentUserService.getAuthenticatedUser();
        requireSupportedRole(utilisateur.getRole());

        String endpoint = normalizeRequired(request.getEndpoint(), "endpoint");

        pushSubscriptionRepository.findByUtilisateurIdAndEndpoint(utilisateur.getId(), endpoint)
                .ifPresent(subscription -> {
                    subscription.setEnabled(Boolean.FALSE);
                    pushSubscriptionRepository.save(subscription);

                    log.info(
                            "Push subscription disabled for userId={} role={} endpoint={}",
                            utilisateur.getId(),
                            utilisateur.getRole().name(),
                            subscription.getEndpoint()
                    );
                });

        return new MessageResponse("Abonnement push desactive avec succes");
    }

    @Override
    @Transactional
    // Deletes one subscription owned by the authenticated user.
    public MessageResponse deleteCurrentUserSubscription(DeletePushSubscriptionRequest request) {
        Utilisateur utilisateur = currentUserService.getAuthenticatedUser();
        requireSupportedRole(utilisateur.getRole());

        String endpoint = normalizeRequired(request.getEndpoint(), "endpoint");
        long deletedCount = pushSubscriptionRepository.deleteByUtilisateurIdAndEndpoint(utilisateur.getId(), endpoint);

        if (deletedCount > 0) {
            log.info(
                    "Push subscription deleted for userId={} role={} endpoint={}",
                    utilisateur.getId(),
                    utilisateur.getRole().name(),
                    endpoint
            );
        }

        return new MessageResponse("Abonnement push supprime avec succes");
    }

    // Accepts only roles covered by the push feature.
    private Role requireSupportedRole(Role role) {
        if (role == Role.PATIENT || role == Role.PHARMACIEN || role == Role.ASSISTANT) {
            return role;
        }

        throw new UnauthorizedException("Current role is not allowed to manage push subscriptions.");
    }

    // Normalizes one required string field.
    private String normalizeRequired(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException(fieldName + " is required");
        }

        String normalized = value.trim();
        if (normalized.isEmpty()) {
            throw new BadRequestException(fieldName + " is required");
        }

        return normalized;
    }

    // Normalizes one optional string field.
    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }

        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }

    // Maps one entity to the API response shape.
    private PushSubscriptionResponse toResponse(PushSubscription subscription) {
        return PushSubscriptionResponse.builder()
                .id(subscription.getId())
                .role(subscription.getRole().name())
                .endpoint(subscription.getEndpoint())
                .enabled(subscription.getEnabled())
                .userAgent(subscription.getUserAgent())
                .createdAt(subscription.getCreatedAt())
                .updatedAt(subscription.getUpdatedAt())
                .lastSeenAt(subscription.getLastSeenAt())
                .build();
    }

    // Maps persisted user push preferences to the API response shape.
    private PushPreferencesResponse toPreferencesResponse(Utilisateur utilisateur) {
        return PushPreferencesResponse.builder()
                .enabled(Boolean.TRUE.equals(utilisateur.getPushNotificationsEnabled()))
                .promptDismissed(Boolean.TRUE.equals(utilisateur.getPushNotificationsPromptDismissed()))
                .build();
    }
}
