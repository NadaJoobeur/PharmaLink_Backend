package pharmalink.app.modules.assistant.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.Setter;
import pharmalink.app.modules.assistant.model.PermissionAssistant;

import java.util.Set;

@Getter
@Setter
public class AssistantCreateRequest {

    @NotBlank(message = "Le nom est obligatoire")
    private String nom;

    @NotBlank(message = "Le prénom est obligatoire")
    private String prenom;

    @NotBlank(message = "L'email est obligatoire")
    @Email(message = "Format email invalide")
    private String email;

    @NotBlank(message = "Le téléphone est obligatoire")
    private String telephone;

    // Au moins une permission doit être accordée dès la création.
    @NotEmpty(message = "Au moins une permission doit être sélectionnée")
    private Set<PermissionAssistant> permissions;
}
