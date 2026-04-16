package pharmalink.app.features.staffProfile.service;

import org.springframework.web.multipart.MultipartFile;
import pharmalink.app.features.staffProfile.dto.ChangePasswordRequest;
import pharmalink.app.features.staffProfile.dto.staffProfileResponse;
import pharmalink.app.features.staffProfile.dto.UpdateStaffProfileRequest;

// Contrat des cas d usage metier du profil personnel du staff connecte.
public interface staffProfileService {

    // Retourne les informations personnelles du membre du staff connecte.
    staffProfileResponse getCurrentStaffProfile(String email);

    // Met a jour les informations personnelles du membre du staff connecte.
    staffProfileResponse updateCurrentStaffProfile(String email, UpdateStaffProfileRequest request);

    // Change le mot de passe du membre du staff connecte.
    void changePassword(String email, ChangePasswordRequest request);

    // Remplace ou ajoute la photo de profil du membre du staff connecte.
    staffProfileResponse updateProfilePhoto(String email, MultipartFile file);
}
