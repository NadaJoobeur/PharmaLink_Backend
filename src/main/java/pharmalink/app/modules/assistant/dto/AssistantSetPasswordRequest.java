package pharmalink.app.modules.assistant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AssistantSetPasswordRequest {

    @NotBlank(message = "Le token d'activation est obligatoire")
    private String token;

    // Mot de passe saisi après clic sur le lien reçu par email.
    @NotBlank(message = "Le mot de passe est obligatoire")
    @Size(min = 8, message = "Le mot de passe doit contenir au moins 8 caractères")
    private String password;
}
