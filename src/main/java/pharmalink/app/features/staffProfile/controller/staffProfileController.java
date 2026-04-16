package pharmalink.app.features.staffProfile.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import pharmalink.app.features.auth.dto.MessageResponse;
import pharmalink.app.features.staffProfile.dto.ChangePasswordRequest;
import pharmalink.app.features.staffProfile.dto.staffProfileResponse;
import pharmalink.app.features.staffProfile.dto.UpdateStaffProfileRequest;
import pharmalink.app.features.staffProfile.service.staffProfileService;

// Expose les endpoints REST du profil personnel pour les comptes staff connectes.
@RestController
@RequestMapping("/api/staff/profile")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('PHARMACIEN', 'ASSISTANT')")
public class staffProfileController {

    private final staffProfileService staffProfileService;

    // Retourne le profil personnel du membre du staff actuellement connecte.
    @GetMapping
    public ResponseEntity<staffProfileResponse> getCurrentStaffProfile(Authentication authentication) {
        return ResponseEntity.ok(
                staffProfileService.getCurrentStaffProfile(authentication.getName())
        );
    }

    // Met a jour les informations personnelles modifiables du membre du staff connecte.
    @PutMapping
    public ResponseEntity<staffProfileResponse> updateCurrentStaffProfile(
            @Valid @RequestBody UpdateStaffProfileRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                staffProfileService.updateCurrentStaffProfile(authentication.getName(), request)
        );
    }

    // Change le mot de passe du membre du staff connecte.
    @PutMapping("/password")
    public ResponseEntity<MessageResponse> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            Authentication authentication
    ) {
        staffProfileService.changePassword(authentication.getName(), request);
        return ResponseEntity.ok(new MessageResponse("Mot de passe modifie avec succes"));
    }
}
