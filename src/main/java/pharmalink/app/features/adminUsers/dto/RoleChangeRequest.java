package pharmalink.app.features.adminUsers.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import pharmalink.app.domain.comptes.model.PermissionAssistant;
import pharmalink.app.domain.comptes.model.Role;

import java.time.LocalDateTime;
import java.util.Set;

@Getter
@Setter
// Transporte les donnees necessaires au changement de role d un utilisateur par l admin.
public class RoleChangeRequest {

    // Nouveau role a attribuer a l utilisateur.
    @NotNull(message = "Le nouveau role est obligatoire.")
    private Role nouveauRole;

    // Si true : le changement est permanent. Si false : temporaire jusqu a dateFinRoleTemporaire.
    @NotNull(message = "Le mode definitif ou temporaire est obligatoire.")
    private Boolean definitif;

    // Obligatoire si definitif = false. Doit etre dans le present ou le futur.
    @FutureOrPresent(message = "La date de fin du role temporaire doit etre dans le present ou le futur.")
    private LocalDateTime dateFinRoleTemporaire;

    // Obligatoire si nouveauRole = PHARMACIEN ou ASSISTANT.
    private Long pharmacieId;

    // Utilise uniquement si nouveauRole = ASSISTANT.
    private Set<PermissionAssistant> permissions;
}
