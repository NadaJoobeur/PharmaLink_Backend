package pharmalink.app.features.myProfile.dto;

import jakarta.validation.constraints.NotBlank;

// Transporte les donnees necessaires au changement de mot de passe utilisateur.
public record ChangeMyPasswordRequest(

        @NotBlank(message = "Le mot de passe actuel est obligatoire")
        String currentPassword,

        @NotBlank(message = "Le nouveau mot de passe est obligatoire")
        String newPassword,

        @NotBlank(message = "La confirmation du mot de passe est obligatoire")
        String confirmPassword
) {
}
