package pharmalink.app.domain.reservations.model;

import jakarta.persistence.CascadeType;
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
import pharmalink.app.domain.ordonnances.model.Ordonnance;
import pharmalink.app.domain.pharmacies.model.Pharmacie;

@Entity
@Table(name = "reservations")
@Getter
@Setter
@NoArgsConstructor
// Représente une réservation de médicaments créée par un patient dans une pharmacie.
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @ManyToOne
    @JoinColumn(name = "pharmacy_id", nullable = false)
    private Pharmacie pharmacie;

    @Column(nullable = false)
    private Boolean hasOrdonnance = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutReservation status = StatutReservation.PENDING;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    // Rempli par le service lorsque la pharmacie passe le statut à CONFIRMED.
    @Column
    private LocalDateTime confirmedAt;

    // Obligatoire lorsque le statut est REFUSED — contient le motif saisi par la pharmacie.
    @Column(length = 1000)
    private String refusalReason;

    @OneToMany(mappedBy = "reservation", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<LigneReservation> items = new ArrayList<>();

    @OneToOne(mappedBy = "reservation", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Ordonnance ordonnance;

    @PrePersist
    // Initialise les horodatages du cycle de vie à la création.
    private void prePersist() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.expiresAt == null) {
            this.expiresAt = now.plusHours(24);
        }
    }

    @PreUpdate
    // Met à jour l'horodatage de modification à chaque mise à jour.
    private void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    // Ajoute une ligne médicament en maintenant la relation propriétaire.
    public void addItem(LigneReservation item) {
        item.setReservation(this);
        this.items.add(item);
    }
}