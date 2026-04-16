package pharmalink.app.features.staffProfile.dto;

import jakarta.validation.constraints.NotBlank;

// DTO de requete utilise pour changer le mot de passe du staff connecte.
public record ChangePasswordRequest(

        @NotBlank(message = "Le mot de passe actuel est obligatoire")
        String currentPassword,

        @NotBlank(message = "Le nouveau mot de passe est obligatoire")
        String newPassword,

        @NotBlank(message = "La confirmation du mot de passe est obligatoire")
        String confirmPassword
) {
}
