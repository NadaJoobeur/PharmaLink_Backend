package pharmalink.app.modules.pharmacie.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Table(name = "pharmacies")
@Getter
@Setter
@NoArgsConstructor
public class Pharmacie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ── Informations pharmacie ────────────────────────────
    @Column(nullable = false)
    private String nom;

    @Column(nullable = false)
    private String telephone;

    @Column(nullable = false)
    private String horaires;           // ex: "08:00-18:00"

    @Column(nullable = false)
    private Boolean estOuvert = false;

    @Column(nullable = false)
    private Boolean estValide = false;

    // ── Adresse ───────────────────────────────────────────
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

    // ── GPS ───────────────────────────────────────────────
    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    // ── Informations propriétaire (données de demande) ───
    @Column(nullable = false)
    private String ownerNom;

    @Column(nullable = false)
    private String ownerPrenom;

    @Column(nullable = false, unique = true)
    private String ownerEmail;

    @Column(nullable = false)
    private String ownerTelephone;

    // ── Documents (chemins fichiers) ──────────────────────
    @Column
    private String cheminCnopt;

    @Column
    private String cheminAutorisation;

    // ── Workflow ──────────────────────────────────────────
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutPharmacie statut = StatutPharmacie.EN_ATTENTE;

    @Column(nullable = false, updatable = false)
    private LocalDateTime dateCreation;

    @Column
    private LocalDateTime dateMiseAJour;

    @Column
    private String motifRefus;         // renseigné uniquement si REFUSEE

    @PrePersist
    private void prePersist() {
        this.dateCreation  = LocalDateTime.now();
        this.dateMiseAJour = LocalDateTime.now();
    }

    @PreUpdate
    private void preUpdate() {
        this.dateMiseAJour = LocalDateTime.now();
    }
}