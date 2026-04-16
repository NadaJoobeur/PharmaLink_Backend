package pharmalink.app.features.staffProfile.dto;

import jakarta.validation.constraints.NotBlank;

// DTO de requete utilise pour modifier les informations personnelles du staff connecte.
public record UpdateStaffProfileRequest(

        @NotBlank(message = "Le nom est obligatoire")
        String nom,

        @NotBlank(message = "Le prenom est obligatoire")
        String prenom,

        @NotBlank(message = "Le telephone est obligatoire")
        String telephone
) {
}
