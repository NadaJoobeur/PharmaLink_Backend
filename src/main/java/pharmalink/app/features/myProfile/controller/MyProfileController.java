package pharmalink.app.features.myProfile.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.multipart.MultipartFile;
import pharmalink.app.features.auth.dto.MessageResponse;
import pharmalink.app.features.myProfile.dto.ChangeMyPasswordRequest;
import pharmalink.app.features.myProfile.dto.MyProfileResponse;
import pharmalink.app.features.myProfile.dto.UpdateMyProfileRequest;
import pharmalink.app.features.myProfile.service.MyProfileService;
import pharmalink.app.features.myProfile.service.ProfilePhotoContent;

// Expose les endpoints REST du profil personnel pour l utilisateur connecte.
@RestController
@RequestMapping("/api/me/profile")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class MyProfileController {

    private final MyProfileService myProfileService;

    // Retourne le profil personnel de l utilisateur actuellement connecte.
    @GetMapping
    public ResponseEntity<MyProfileResponse> getCurrentProfile(Authentication authentication) {
        return ResponseEntity.ok(
                myProfileService.getCurrentProfile(authentication.getName())
        );
    }

    // Retourne la photo de profil de l utilisateur actuellement connecte.
    @GetMapping("/photo")
    public ResponseEntity<Resource> getCurrentProfilePhoto(Authentication authentication) {
        ProfilePhotoContent photoContent = myProfileService.getCurrentProfilePhoto(authentication.getName());

        return ResponseEntity.ok()
                .contentType(photoContent.mediaType())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"" + photoContent.fileName() + "\""
                )
                .header(HttpHeaders.CACHE_CONTROL, "no-store, no-cache, must-revalidate")
                .header(HttpHeaders.PRAGMA, "no-cache")
                .body(photoContent.resource());
    }

    // Met a jour les informations personnelles modifiables de l utilisateur connecte.
    @PutMapping
    public ResponseEntity<MyProfileResponse> updateCurrentProfile(
            @Valid @RequestBody UpdateMyProfileRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                myProfileService.updateCurrentProfile(authentication.getName(), request)
        );
    }

    // Change le mot de passe de l utilisateur connecte.
    @PutMapping("/password")
    public ResponseEntity<MessageResponse> changePassword(
            @Valid @RequestBody ChangeMyPasswordRequest request,
            Authentication authentication
    ) {
        myProfileService.changePassword(authentication.getName(), request);
        return ResponseEntity.ok(new MessageResponse("Mot de passe modifie avec succes"));
    }

    // Remplace ou ajoute la photo de profil de l utilisateur connecte.
    @PostMapping(value = "/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<MyProfileResponse> updateProfilePhoto(
            @RequestParam("file") MultipartFile file,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                myProfileService.updateProfilePhoto(authentication.getName(), file)
        );
    }
}
