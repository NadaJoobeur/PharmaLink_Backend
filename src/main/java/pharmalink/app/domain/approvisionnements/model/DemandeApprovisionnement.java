package pharmalink.app.domain.approvisionnements.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.domain.medicaments.model.Medicament;
import pharmalink.app.domain.ordonnances.model.Ordonnance;
import pharmalink.app.domain.pharmacies.model.Pharmacie;

@Entity
@Table(name = "demandes_approvisionnement")
@Getter
@Setter
@NoArgsConstructor
// Represents one supply request sent by a patient to a pharmacy.
public class DemandeApprovisionnement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pharmacie_id", nullable = false)
    private Pharmacie pharmacie;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "medicament_id")
    private Medicament medicament;

    @Column(name = "nom_medicament_libre", length = 255)
    private String nomMedicamentLibre;

    @Column(name = "forme_pharmaceutique", length = 100)
    private String formePharmaceutique;

    @Column(length = 100)
    private String dose;

    @Column(length = 50)
    private String unite;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ordonnance_id")
    private Ordonnance ordonnance;

    @Column(length = 500)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutDemande statut = StatutDemande.EN_ATTENTE;

    @Column(name = "note_pharmacien", length = 500)
    private String notePharmacien;

    @Column(name = "delai_estime", length = 100)
    private String delaiEstime;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    // Retained for schema compatibility, no longer drives business expiration.
    @Column(nullable = false)
    private LocalDateTime expiresAtAttente;

    // Retained for schema compatibility, no longer drives business expiration.
    @Column
    private LocalDateTime expiresAtDisponible;

    @PrePersist
    private void prePersist() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.expiresAtAttente == null) {
            this.expiresAtAttente = now;
        }
    }

    @PreUpdate
    private void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}