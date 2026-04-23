package pharmalink.app.domain.medicaments.model;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pharmalink.app.domain.stocks.model.Stock;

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

    // Correspond au dosageAmount du contrat front.
    @Column(nullable = false)
    private String dosage;

    // Nullable pour garder la compatibilite avec les anciennes lignes.
    @Column(name = "unite_dosage")
    private String uniteDosage;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FormeMedicament forme;

    // Nullable during the merge transition because demo seed data does not always provide it.
    @Column
    private String laboratoire;

    @OneToMany(mappedBy = "medicament")
    private List<Stock> stocks = new ArrayList<>();
}
