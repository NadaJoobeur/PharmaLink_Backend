package pharmalink.app.domain.pharmacies.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

// Represente une pharmacie et son etat dans le workflow d'inscription.
@Entity
@Table(name = "pharmacies")
@Getter
@Setter
@NoArgsConstructor
public class Pharmacie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nom;

    @Column
    private String telephone;

    @Column
    private String horaires;

    @Column(nullable = false)
    private Boolean estOuvert = false;

    @Column
    private String numeroBatiment;

    @Column
    private String rue;

    @Column
    private String ville;

    @Column
    private Integer codePostal;

    @Column
    private String pays;

    @Column
    private Double latitude;

    @Column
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

    @PrePersist
    private void prePersist() {
        this.dateCreation = LocalDateTime.now();
        this.dateMiseAJour = LocalDateTime.now();
    }

    @PreUpdate
    private void preUpdate() {
        this.dateMiseAJour = LocalDateTime.now();
    }
}
