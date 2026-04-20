package pharmalink.app.features.adminUsers.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;
import pharmalink.app.features.auth.validation.PasswordRules;

// Porte les champs communs de creation admin-driven des comptes.
@Getter
@Setter
public abstract class AbstractAdminUserCreateRequest {

    @NotBlank(message = "Le prenom est obligatoire")
    private String prenom;

    @NotBlank(message = "Le nom est obligatoire")
    private String nom;

    @NotBlank(message = "L'email est obligatoire")
    @Email(message = "Format email invalide")
    private String email;

    @NotBlank(message = "Le telephone est obligatoire")
    private String telephone;

    @NotNull(message = "Le mode de mot de passe est obligatoire")
    private PasswordMode passwordMode;

    @Pattern(regexp = PasswordRules.REGEX, message = PasswordRules.MESSAGE)
    private String password;
}
