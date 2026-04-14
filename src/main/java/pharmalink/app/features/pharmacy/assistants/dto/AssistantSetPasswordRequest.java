package pharmalink.app.features.pharmacy.assistants.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
// Transporte le token et le mot de passe choisis par l'assistant.
public class AssistantSetPasswordRequest {

    @NotBlank(message = "Le token d'activation est obligatoire")
    private String token;

    // Mot de passe saisi aprÃ¨s clic sur le lien reÃ§u par email.
    @NotBlank(message = "Le mot de passe est obligatoire")
    @Size(min = 8, message = "Le mot de passe doit contenir au moins 8 caractÃ¨res")
    private String password;
}

