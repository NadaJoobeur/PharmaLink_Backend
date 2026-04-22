package pharmalink.app.domain.reservations.model;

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
@Table(name = "lignes_reservation")
@Getter
@Setter
@NoArgsConstructor
// Represents one medication line inside a reservation.
public class LigneReservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "reservation_id", nullable = false)
    private Reservation reservation;

    @ManyToOne
    @JoinColumn(name = "medication_id", nullable = false)
    private Medicament medicament;

    @Column(nullable = false)
    private Integer quantity;
}


