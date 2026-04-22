package pharmalink.app.domain.ordonnances.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pharmalink.app.domain.medicaments.model.Medicament;

@Entity
@Table(name = "ordonnances_medicaments_extraits")
@Getter
@Setter
@NoArgsConstructor
// Represents one medication candidate extracted from an ordonnance image.
public class MedicamentExtrait {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "ordonnance_id", nullable = false)
    private Ordonnance ordonnance;

    @ManyToOne
    @JoinColumn(name = "medication_id")
    private Medicament medicament;

    @Column(nullable = false)
    private String detectedName;

    @Column
    private String detectedDosage;

    @Column(nullable = false)
    private Double confidence = 0D;
}


