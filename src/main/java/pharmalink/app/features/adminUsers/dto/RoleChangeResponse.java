package pharmalink.app.features.adminUsers.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
// Transporte le resultat d un changement de role avec le detail mis a jour et un message lisible.
public class RoleChangeResponse {

    // Detail complet de l utilisateur apres le changement de role.
    private AdminUserDetailResponse utilisateur;

    // Message lisible decrivant l operation effectuee (ex: "Role change de PATIENT vers PHARMACIEN").
    private String messageInfo;
}
