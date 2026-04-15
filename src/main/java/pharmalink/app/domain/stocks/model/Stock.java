package pharmalink.app.domain.stocks.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pharmalink.app.domain.medicaments.model.Medicament;
import pharmalink.app.domain.pharmacies.model.Pharmacie;

// Entite representant le stock d un medicament dans une pharmacie donnee.
@Entity
@Table(
        name = "stocks",
        uniqueConstraints = {   // Assure qu une pharmacie ne peut avoir qu un seul stock pour la même référence de médicament.
                @UniqueConstraint(
                        name = "uk_stock_pharmacie_medicament",
                        columnNames = {"pharmacie_id", "medicament_id"}
                )
        },
        indexes = {
                @Index(name = "idx_stock_pharmacie", columnList = "pharmacie_id"),
                @Index(name = "idx_stock_medicament", columnList = "medicament_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
public class Stock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pharmacie_id", nullable = false)
    private Pharmacie pharmacie;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "medicament_id", nullable = false)
    private Medicament medicament;

    @Column(nullable = false)
    private Integer quantite;

    @Column(name = "prix_vente", nullable = false, precision = 10, scale = 3)
    private BigDecimal prixVente;

    @Column(name = "seuil_alerte", nullable = false)
    private Integer seuilAlerte;

    @Column(name = "date_maj", nullable = false)
    private LocalDateTime dateMaj;

    // Initialise la date de mise a jour lors de la creation du stock.
    @PrePersist
    private void prePersist() {
        this.dateMaj = LocalDateTime.now();
    }

    // Actualise la date de mise a jour avant chaque modification du stock.
    @PreUpdate
    private void preUpdate() {
        this.dateMaj = LocalDateTime.now();
    }
}
