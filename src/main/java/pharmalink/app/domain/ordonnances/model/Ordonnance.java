package pharmalink.app.domain.ordonnances.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.domain.reservations.model.Reservation;

@Entity
@Table(name = "ordonnances")
@Getter
@Setter
@NoArgsConstructor
// Represents a prescription uploaded by a patient.
public class Ordonnance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @OneToOne
    @JoinColumn(name = "reservation_id", unique = true)
    private Reservation reservation;

    @Column(nullable = false)
    private String imageUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutOrdonnance status = StatutOrdonnance.UPLOADED;

    @Column(length = 5000)
    private String extractedText;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "ordonnance", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<MedicamentExtrait> medicamentExtraits = new ArrayList<>();

    @PrePersist
// Initializes ordonnance timestamps before insertion.
    private void prePersist() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
// Refreshes modification timestamp on updates.
    private void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

// Adds one extracted medication while setting ownership link.
    public void addMedicamentExtrait(MedicamentExtrait extractedMedicament) {
        extractedMedicament.setOrdonnance(this);
        this.medicamentExtraits.add(extractedMedicament);
    }
}


