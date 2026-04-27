package pharmalink.app.features.myProfile.service;

import org.springframework.web.multipart.MultipartFile;
import pharmalink.app.features.myProfile.dto.ChangeMyPasswordRequest;
import pharmalink.app.features.myProfile.dto.MyProfileResponse;
import pharmalink.app.features.myProfile.dto.UpdateMyProfileRequest;

// Definit les cas d usage du profil personnel de l utilisateur connecte.
public interface MyProfileService {

    // Retourne les informations personnelles de l utilisateur connecte.
    MyProfileResponse getCurrentProfile(String email);

    // Retourne la photo de profil de l utilisateur connecte.
    ProfilePhotoContent getCurrentProfilePhoto(String email);

    // Met a jour les informations personnelles de l utilisateur connecte.
    MyProfileResponse updateCurrentProfile(String email, UpdateMyProfileRequest request);

    // Change le mot de passe de l utilisateur connecte.
    void changePassword(String email, ChangeMyPasswordRequest request);

    // Remplace ou ajoute la photo de profil de l utilisateur connecte.
    MyProfileResponse updateProfilePhoto(String email, MultipartFile file);
}
