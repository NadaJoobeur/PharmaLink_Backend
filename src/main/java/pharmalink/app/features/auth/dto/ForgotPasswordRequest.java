package pharmalink.app.features.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
// Transporte l'email saisi pour demander un lien de reinitialisation.
public class ForgotPasswordRequest {

    @NotBlank(message = "email is required")
    @Email(message = "email format is invalid")
    private String email;
}
