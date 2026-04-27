package pharmalink.app.features.adminUsers.service;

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
import pharmalink.app.features.adminUsers.dto.UpdateAdminUserRequest;
import pharmalink.app.features.auth.dto.MessageResponse;
import pharmalink.app.features.myProfile.service.ProfilePhotoContent;

import java.util.List;

// Definit les cas d usage de la gestion admin des utilisateurs.
public interface AdminUsersService {

    AdminUsersListResponse getUsers(String currentAdminEmail, String search, Role role, StatutUtilisateur statut);

    AdminUserDetailResponse getUserDetail(String currentAdminEmail, Long userId);

    ProfilePhotoContent getUserPhoto(String currentAdminEmail, Long userId);

    AdminUserDetailResponse updateUser(String currentAdminEmail, Long userId, UpdateAdminUserRequest request);

    MessageResponse deleteUser(String currentAdminEmail, Long userId);

    AdminUserCreationResponse createAdmin(String currentAdminEmail, CreateManagedUserRequest request);

    AdminUserCreationResponse createPatient(String currentAdminEmail, CreateManagedUserRequest request);

    AdminUserCreationResponse createAssistant(String currentAdminEmail, CreateManagedAssistantRequest request);

    AdminUserCreationResponse createPharmacienWithNewPharmacy(
            String currentAdminEmail,
            CreateManagedPharmacienWithNewPharmacyRequest request
    );

    AdminUserCreationResponse createPharmacienForExistingPharmacy(
            String currentAdminEmail,
            Long pharmacieId,
            CreateManagedUserRequest request
    );

    List<AdminUserPharmacyOptionResponse> getEligiblePharmacies(
            String currentAdminEmail,
            AdminUserPharmacySelectionFlow flow
    );
}
