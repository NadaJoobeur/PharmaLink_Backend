package pharmalink.app.features.adminUsers.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import pharmalink.app.domain.comptes.model.Role;
import pharmalink.app.domain.comptes.model.StatutUtilisateur;
import pharmalink.app.features.adminUsers.dto.AdminUserCreationResponse;
import pharmalink.app.features.adminUsers.dto.AdminUserDetailResponse;
import pharmalink.app.features.adminUsers.dto.AdminUserPharmacyOptionResponse;
import pharmalink.app.features.adminUsers.dto.AdminUserPharmacySelectionFlow;
import pharmalink.app.features.adminUsers.dto.AdminUsersListResponse;
import pharmalink.app.features.adminUsers.dto.CreateManagedAssistantRequest;
import pharmalink.app.features.adminUsers.dto.CreateManagedPharmacienWithNewPharmacyRequest;
import pharmalink.app.features.adminUsers.dto.CreateManagedUserRequest;
import pharmalink.app.features.adminUsers.dto.RoleChangeRequest;
import pharmalink.app.features.adminUsers.dto.RoleChangeResponse;
import pharmalink.app.features.adminUsers.dto.UpdateAdminUserRequest;
import pharmalink.app.features.adminUsers.service.AdminUsersService;
import pharmalink.app.features.adminUsers.service.RoleChangeService;
import pharmalink.app.features.auth.dto.MessageResponse;
import pharmalink.app.features.myProfile.service.ProfilePhotoContent;

import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
// Expose les endpoints de lecture et creation de la gestion admin des utilisateurs.
public class AdminUsersController {

    private final AdminUsersService adminUsersService;
    private final RoleChangeService roleChangeService;

    @GetMapping
    public ResponseEntity<AdminUsersListResponse> getUsers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) StatutUtilisateur statut,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                adminUsersService.getUsers(authentication.getName(), search, role, statut)
        );
    }

    @GetMapping("/pharmacy-options")
    public ResponseEntity<List<AdminUserPharmacyOptionResponse>> getEligiblePharmacies(
            @RequestParam AdminUserPharmacySelectionFlow flow,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                adminUsersService.getEligiblePharmacies(authentication.getName(), flow)
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<AdminUserDetailResponse> getUserDetail(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                adminUsersService.getUserDetail(authentication.getName(), id)
        );
    }

    @GetMapping("/{id}/photo")
    public ResponseEntity<Resource> getUserPhoto(
            @PathVariable Long id,
            Authentication authentication
    ) {
        ProfilePhotoContent photoContent = adminUsersService.getUserPhoto(authentication.getName(), id);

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

    @PutMapping("/{id}")
    public ResponseEntity<AdminUserDetailResponse> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UpdateAdminUserRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                adminUsersService.updateUser(authentication.getName(), id, request)
        );
    }

    @PatchMapping("/{id}/role")
    // Applique un changement de role definitif ou temporaire a un utilisateur.
    public ResponseEntity<RoleChangeResponse> changeUserRole(
            @PathVariable Long id,
            @Valid @RequestBody RoleChangeRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                roleChangeService.changeRole(authentication.getName(), id, request)
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<MessageResponse> deleteUser(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ResponseEntity.ok(
                adminUsersService.deleteUser(authentication.getName(), id)
        );
    }

    @PostMapping("/admins")
    public ResponseEntity<AdminUserCreationResponse> createAdmin(
            @Valid @RequestBody CreateManagedUserRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                adminUsersService.createAdmin(authentication.getName(), request)
        );
    }

    @PostMapping("/patients")
    public ResponseEntity<AdminUserCreationResponse> createPatient(
            @Valid @RequestBody CreateManagedUserRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                adminUsersService.createPatient(authentication.getName(), request)
        );
    }

    @PostMapping("/assistants")
    public ResponseEntity<AdminUserCreationResponse> createAssistant(
            @Valid @RequestBody CreateManagedAssistantRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                adminUsersService.createAssistant(authentication.getName(), request)
        );
    }

    @PostMapping("/pharmaciens/new-pharmacy")
    public ResponseEntity<AdminUserCreationResponse> createPharmacienWithNewPharmacy(
            @Valid @RequestBody CreateManagedPharmacienWithNewPharmacyRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                adminUsersService.createPharmacienWithNewPharmacy(authentication.getName(), request)
        );
    }

    @PostMapping("/pharmacies/{pharmacieId}/pharmaciens")
    public ResponseEntity<AdminUserCreationResponse> createPharmacienForExistingPharmacy(
            @PathVariable Long pharmacieId,
            @Valid @RequestBody CreateManagedUserRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                adminUsersService.createPharmacienForExistingPharmacy(
                        authentication.getName(),
                        pharmacieId,
                        request
                )
        );
    }
}
