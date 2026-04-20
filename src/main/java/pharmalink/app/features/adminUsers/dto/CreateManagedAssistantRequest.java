package pharmalink.app.features.adminUsers.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import pharmalink.app.domain.accounts.model.PermissionAssistant;

import java.util.Set;

// Porte les champs requis pour creer un assistant depuis l admin.
@Getter
@Setter
public class CreateManagedAssistantRequest extends AbstractAdminUserCreateRequest {

    @NotNull(message = "La pharmacie est obligatoire")
    private Long pharmacieId;

    @NotEmpty(message = "Au moins une permission doit etre selectionnee")
    private Set<PermissionAssistant> permissions;
}
