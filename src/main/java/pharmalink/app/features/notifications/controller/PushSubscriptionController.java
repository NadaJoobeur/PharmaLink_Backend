package pharmalink.app.features.notifications.controller;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pharmalink.app.features.auth.dto.MessageResponse;
import pharmalink.app.features.notifications.dto.CreatePushSubscriptionRequest;
import pharmalink.app.features.notifications.dto.DeletePushSubscriptionRequest;
import pharmalink.app.features.notifications.dto.PushPreferencesResponse;
import pharmalink.app.features.notifications.dto.PushSubscriptionResponse;
import pharmalink.app.features.notifications.dto.UpdatePushPreferencesRequest;
import pharmalink.app.features.notifications.service.PushSubscriptionService;

@RestController
@RequestMapping("/api/push-subscriptions")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('PATIENT', 'PHARMACIEN', 'ASSISTANT')")
// Exposes push subscription management endpoints for supported roles.
public class PushSubscriptionController {

    private final PushSubscriptionService pushSubscriptionService;

    @PostMapping
    // Creates or refreshes one push subscription for the authenticated user.
    public ResponseEntity<PushSubscriptionResponse> createSubscription(
            @Valid @RequestBody CreatePushSubscriptionRequest request
    ) {
        return ResponseEntity.ok(pushSubscriptionService.saveCurrentUserSubscription(request));
    }

    @GetMapping("/me")
    // Returns push subscriptions linked to the authenticated user.
    public ResponseEntity<List<PushSubscriptionResponse>> getMySubscriptions() {
        return ResponseEntity.ok(pushSubscriptionService.getCurrentUserSubscriptions());
    }

    @GetMapping("/preferences")
    // Returns the database-backed push preference state of the authenticated user.
    public ResponseEntity<PushPreferencesResponse> getMyPreferences() {
        return ResponseEntity.ok(pushSubscriptionService.getCurrentUserPreferences());
    }

    @PatchMapping("/preferences")
    // Updates the database-backed push preference state of the authenticated user.
    public ResponseEntity<PushPreferencesResponse> updateMyPreferences(
            @RequestBody UpdatePushPreferencesRequest request
    ) {
        return ResponseEntity.ok(pushSubscriptionService.updateCurrentUserPreferences(request));
    }

    @PatchMapping("/disable")
    // Disables one push subscription linked to the authenticated user.
    public ResponseEntity<MessageResponse> disableSubscription(
            @Valid @RequestBody DeletePushSubscriptionRequest request
    ) {
        return ResponseEntity.ok(pushSubscriptionService.disableCurrentUserSubscription(request));
    }

    @DeleteMapping
    // Deletes one push subscription linked to the authenticated user.
    public ResponseEntity<MessageResponse> deleteSubscription(
            @Valid @RequestBody DeletePushSubscriptionRequest request
    ) {
        return ResponseEntity.ok(pushSubscriptionService.deleteCurrentUserSubscription(request));
    }
}
