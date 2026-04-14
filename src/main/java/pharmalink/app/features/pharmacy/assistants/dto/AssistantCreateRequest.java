package pharmalink.app.features.pharmacy.assistants.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;
import pharmalink.app.domain.accounts.model.PermissionAssistant;

import java.util.Set;

@Getter
@Setter
// Regroupe les informations necessaires a l'invitation d'un assistant.
public class AssistantCreateRequest {

    @NotBlank(message = "Le nom est obligatoire")
    private String nom;

    @NotBlank(message = "Le prÃ©nom est obligatoire")
    private String prenom;

    @NotBlank(message = "L'email est obligatoire")
    @Email(message = "Format email invalide")
    private String email;

    @NotBlank(message = "Le tÃ©lÃ©phone est obligatoire")
    private String telephone;

    // Au moins une permission doit Ãªtre accordÃ©e dÃ¨s la crÃ©ation.
    @NotEmpty(message = "Au moins une permission doit Ãªtre sÃ©lectionnÃ©e")
    private Set<PermissionAssistant> permissions;
}

