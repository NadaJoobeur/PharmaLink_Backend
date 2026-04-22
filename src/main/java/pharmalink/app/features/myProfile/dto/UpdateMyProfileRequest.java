package pharmalink.app.features.myProfile.dto;

import jakarta.validation.constraints.NotBlank;

// Transporte les champs personnels modifiables du profil utilisateur.
public record UpdateMyProfileRequest(

        @NotBlank(message = "Le nom est obligatoire")
        String nom,

        @NotBlank(message = "Le prenom est obligatoire")
        String prenom,

        @NotBlank(message = "Le telephone est obligatoire")
        String telephone
) {
}
