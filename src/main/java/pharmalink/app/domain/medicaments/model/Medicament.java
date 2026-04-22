package pharmalink.app.domain.medicaments.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "medicaments")
@Getter
@Setter
@NoArgsConstructor
// Represents a medication searchable by patient users.
public class Medicament {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column
    private String dci;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FormeMedicament form;

    @Column
    private String dosageAmount;

    @Column(nullable = false)
    private String dosageUnit = "mg";

    @Column(name = "generic_medication", nullable = false)
    private Boolean genericMedicament = false;

    @ManyToOne
    @JoinColumn(name = "generic_of_id")
    private Medicament genericOf;
}


