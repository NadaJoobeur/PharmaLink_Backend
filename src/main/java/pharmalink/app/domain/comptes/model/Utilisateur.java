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

    @Column(nullable = false)
    private Boolean createdByAdmin;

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
    }
}
