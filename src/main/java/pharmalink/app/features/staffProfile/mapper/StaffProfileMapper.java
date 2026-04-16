package pharmalink.app.features.staffProfile.mapper;

import org.springframework.stereotype.Component;

import pharmalink.app.domain.accounts.model.Utilisateur;
import pharmalink.app.features.staffProfile.dto.staffProfileResponse;
import pharmalink.app.features.staffProfile.dto.UpdateStaffProfileRequest;

// Mapper convertissant l entite Utilisateur pour la feature de profil staff.
@Component
public class StaffProfileMapper {

    // Convertit un utilisateur du staff en reponse exploitable par le frontend.
    public staffProfileResponse toResponse(Utilisateur utilisateur) {
        return staffProfileResponse.builder()
                .id(utilisateur.getId())
                .nom(utilisateur.getNom())
                .prenom(utilisateur.getPrenom())
                .email(utilisateur.getEmail())
                .telephone(utilisateur.getTelephone())
                .photoPath(utilisateur.getPhotoPath())
                .role(utilisateur.getRole())
                .build();
    }

    // Applique les champs modifiables du profil staff sur l entite utilisateur.
    public void updateEntity(Utilisateur utilisateur, UpdateStaffProfileRequest request) {
        utilisateur.setNom(request.nom().trim());
        utilisateur.setPrenom(request.prenom().trim());
        utilisateur.setTelephone(request.telephone().trim());
    }
}
