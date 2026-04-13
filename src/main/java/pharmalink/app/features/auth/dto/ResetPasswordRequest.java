package pharmalink.app.features.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;
import pharmalink.app.features.auth.validation.PasswordRules;

@Getter
@Setter
// Transporte le token de reset et le nouveau mot de passe demande.
public class ResetPasswordRequest {

    @NotBlank(message = "token is required")
    private String token;

    @NotBlank(message = "newPassword is required")
    @Pattern(regexp = PasswordRules.REGEX, message = PasswordRules.MESSAGE)
    private String newPassword;

    @NotBlank(message = "confirmPassword is required")
    private String confirmPassword;
}
