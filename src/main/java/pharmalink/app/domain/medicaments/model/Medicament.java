package pharmalink.app.domain.medicaments.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Entite de referentiel representant un medicament partage dans l application.
@Entity
@Table(
        name = "medicaments",
        indexes = {
                @Index(name = "idx_medicament_nom_commercial", columnList = "nom_commercial"),
                @Index(name = "idx_medicament_dci", columnList = "dci"),
                @Index(name = "idx_medicament_laboratoire", columnList = "laboratoire")
        }
)
@Getter
@Setter
@NoArgsConstructor
public class Medicament {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nom_commercial", nullable = false)
    private String nomCommercial;

    @Column(nullable = false)
    private String dci;

    @Column(nullable = false)
    private String dosage;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FormeGalenique forme;

    @Column(nullable = false)
    private String laboratoire;
}
