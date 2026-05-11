package pharmalink.app.features.adminUsers.dto;

import java.time.LocalDateTime;
import java.util.Set;

import lombok.Builder;
import lombok.Getter;
import pharmalink.app.domain.comptes.model.AccountDisplayStatus;
import pharmalink.app.domain.comptes.model.PermissionAssistant;
import pharmalink.app.domain.comptes.model.Role;
import pharmalink.app.domain.comptes.model.StatutAssistant;
import pharmalink.app.domain.comptes.model.StatutUtilisateur;

@Getter
@Builder
// Transporte le detail complet d un utilisateur pour l admin.
public class AdminUserDetailResponse {

    private Long id;
    private String prenom;
    private String nom;
    private String email;
    private String telephone;
    private String photoPath;
    private Role role;
    private StatutUtilisateur statut;
    private AccountDisplayStatus displayStatus;
    private Boolean createdByAdmin;
    private LocalDateTime dateInscription;

    private Double latitude;
    private Double longitude;

    private Boolean totpConfigured;

    private Long pharmacieId;
    private String pharmacieName;
    private Long pharmacienId;
    private String pharmacienNomComplet;

    private Set<PermissionAssistant> permissions;
    private StatutAssistant statutAssistant;
    private LocalDateTime dateDernierEnvoiInvitation;
    private LocalDateTime dateActivation;

    // ── Role temporaire ───────────────────────────────────────────────────────
    // Role d origine avant le changement temporaire (null si role definitif).
    private Role roleOriginel;

    // Date d expiration du role temporaire (null si role definitif).
    private LocalDateTime dateFinRoleTemporaire;

    // Vrai si l utilisateur est actuellement sous un role temporaire.
    private Boolean roleTemporaireActif;
    // ─────────────────────────────────────────────────────────────────────────
}
