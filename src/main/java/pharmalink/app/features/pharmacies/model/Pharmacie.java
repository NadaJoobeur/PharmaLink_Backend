package pharmalink.app.features.pharmacies.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

// Ce fichier reprÃ©sente l'entitÃ© pharmacie stockÃ©e en base.
// Il contient les donnÃ©es mÃ©tier de la demande, du workflow et de l'invitation d'activation.
@Entity
@Table(name = "pharmacies")
@Getter
@Setter
@NoArgsConstructor
// Represente une pharmacie et son etat dans le workflow d'inscription.
public class Pharmacie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nom;

    @Column(nullable = false)
    private String telephone;

    @Column(nullable = false)
    private String horaires;

    @Column(nullable = false)
    private Boolean estOuvert = false;

    @Column(nullable = false)
    private String numeroBatiment;

    @Column(nullable = false)
    private String rue;

    @Column(nullable = false)
    private String ville;

    @Column(nullable = false)
    private Integer codePostal;

    @Column(nullable = false)
    private String pays;

    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    @Column(nullable = false)
    private String ownerNom;

    @Column(nullable = false)
    private String ownerPrenom;

    @Column(nullable = false, unique = true)
    private String ownerEmail;

    @Column(nullable = false)
    private String ownerTelephone;

    @Column
    private String cheminCnopt;

    @Column
    private String cheminAutorisation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutPharmacie statut = StatutPharmacie.EN_ATTENTE;

    @Column
    private LocalDateTime dateEnvoiLienActivation;

    @Column(nullable = false, updatable = false)
    private LocalDateTime dateCreation;

    @Column
    private LocalDateTime dateMiseAJour;

    @Column
    private String motifRefus;

    // Cette mÃ©thode initialise les dates lors de la crÃ©ation.
    // Elle garde un historique simple du cycle de vie de la pharmacie.
    @PrePersist
// Initialise les dates de creation et de mise a jour avant insertion.
    private void prePersist() {
        this.dateCreation = LocalDateTime.now();
        this.dateMiseAJour = LocalDateTime.now();
    }

    // Cette mÃ©thode met Ã  jour automatiquement la date de modification.
    // Elle permet de savoir quand la pharmacie a Ã©tÃ© modifiÃ©e pour la derniÃ¨re fois.
    @PreUpdate
// Met a jour automatiquement la date de modification avant sauvegarde.
    private void preUpdate() {
        this.dateMiseAJour = LocalDateTime.now();
    }
}
