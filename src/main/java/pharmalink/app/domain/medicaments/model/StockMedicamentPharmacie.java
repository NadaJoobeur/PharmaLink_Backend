package pharmalink.app.domain.medicaments.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
import pharmalink.app.domain.pharmacies.model.Pharmacie;

@Entity
@Table(name = "stocks_medicaments_pharmacie")
@Getter
@Setter
@NoArgsConstructor
// Stores available quantity of a medication in a pharmacy.
public class StockMedicamentPharmacie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "pharmacie_id", nullable = false)
    private Pharmacie pharmacie;

    @ManyToOne
    @JoinColumn(name = "medication_id", nullable = false)
    private Medicament medicament;

    @Column(nullable = false)
    private Integer availableQuantity = 0;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
// Maintains stock update timestamp automatically.
    private void updateTimestamp() {
        this.updatedAt = LocalDateTime.now();
    }
}


