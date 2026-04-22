package pharmalink.app.features.myProfile.mapper;

import org.springframework.stereotype.Component;
import pharmalink.app.domain.accounts.model.Utilisateur;
import pharmalink.app.features.myProfile.dto.MyProfileResponse;
import pharmalink.app.features.myProfile.dto.UpdateMyProfileRequest;

// Convertit l entite Utilisateur pour la feature de profil personnel connecte.
@Component
public class MyProfileMapper {

    // Convertit l utilisateur connecte en reponse exploitable par le frontend.
    public MyProfileResponse toResponse(Utilisateur utilisateur) {
        return MyProfileResponse.builder()
                .id(utilisateur.getId())
                .nom(utilisateur.getNom())
                .prenom(utilisateur.getPrenom())
                .email(utilisateur.getEmail())
                .telephone(utilisateur.getTelephone())
                .photoPath(utilisateur.getPhotoPath())
                .role(utilisateur.getRole())
                .build();
    }

    // Applique les champs modifiables du profil sur l entite utilisateur.
    public void updateEntity(Utilisateur utilisateur, UpdateMyProfileRequest request) {
        utilisateur.setNom(request.nom().trim());
        utilisateur.setPrenom(request.prenom().trim());
        utilisateur.setTelephone(request.telephone().trim());
    }
}
