package pharmalink.app.features.adminUsers.dto;

import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Getter;
import pharmalink.app.domain.comptes.model.AccountDisplayStatus;
import pharmalink.app.domain.comptes.model.Role;
import pharmalink.app.domain.comptes.model.StatutAssistant;
import pharmalink.app.domain.comptes.model.StatutUtilisateur;

@Getter
@Builder
// Transporte une ligne utilisateur pour la liste admin.
public class AdminUserSummaryResponse {

    private Long id;
    private String prenom;
    private String nom;
    private String email;
    private String telephone;
    private Role role;
    private StatutUtilisateur statut;
    private AccountDisplayStatus displayStatus;
    private StatutAssistant statutAssistant;
    private LocalDateTime dateInscription;
    private Boolean createdByAdmin;
    private String photoPath;
    private Long pharmacieId;
    private String pharmacieName;
}
