package pharmalink.app.domain.comptes.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "utilisateurs")
@Inheritance(strategy = InheritanceType.JOINED)
@Getter
@Setter
@NoArgsConstructor
// Porte les informations communes a tous les utilisateurs de la plateforme.
public abstract class Utilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String nom;

    @Column(nullable = false)
    private String prenom;

    @Column(nullable = false, unique = true)
    private String email;

    private String telephone;

    private String photoPath;

    @Column(nullable = false, updatable = false)
    private LocalDateTime dateInscription;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutUtilisateur statut;

    @Column(name = "suspended_by_pharmacy")
    private Boolean suspendedByPharmacy = Boolean.FALSE;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut_avant_suspension_pharmacie", length = 20)
    private StatutUtilisateur statutAvantSuspensionPharmacie;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Column(name = "push_notifications_enabled", nullable = false)
    private Boolean pushNotificationsEnabled = Boolean.FALSE;

    @Column(name = "push_notifications_prompt_dismissed", nullable = false)
    private Boolean pushNotificationsPromptDismissed = Boolean.FALSE;

    // ── Gestion du changement de role temporaire ──────────────────────────────
    // Role d origine avant un changement temporaire (null si role definitif).
    @Enumerated(EnumType.STRING)
    @Column(name = "role_originel", nullable = true)
    private Role roleOriginel;

    // Date a laquelle le role temporaire expire et le role originel est restaure.
    @Column(name = "date_fin_role_temporaire", nullable = true)
    private LocalDateTime dateFinRoleTemporaire;

    // Indique si l utilisateur est actuellement sous un role temporaire.
    @Column(name = "role_temporaire_actif", nullable = false)
    private Boolean roleTemporaireActif = Boolean.FALSE;

    // Memorise l id de la pharmacie d origine quand un employe change de role temporairement.
    @Column(name = "pharmacie_original_id", nullable = true)
    private Long pharmacieOriginalId;
    // ─────────────────────────────────────────────────────────────────────────

    @Column(nullable = false)
    private Boolean createdByAdmin;

    @Column(nullable = false)
    private Boolean passwordChangeRequired = Boolean.FALSE;

    @Column(unique = true)
    private String emailVerificationToken;

    private LocalDateTime emailVerificationTokenExpiresAt;

    @Column(unique = true)
    private String passwordResetToken;

    private LocalDateTime passwordResetTokenExpiresAt;

    @PrePersist
    // Initialise la date d inscription avant la premiere persistence.
    private void prePersist() {
        this.dateInscription = LocalDateTime.now();
        if (this.pushNotificationsEnabled == null) {
            this.pushNotificationsEnabled = Boolean.FALSE;
        }
        if (this.pushNotificationsPromptDismissed == null) {
            this.pushNotificationsPromptDismissed = Boolean.FALSE;
        }
    }
}
