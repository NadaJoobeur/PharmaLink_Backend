package pharmalink.app.domain.reservations.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pharmalink.app.domain.reservations.model.Reservation;

@Repository
// Provides reservation persistence access methods.
public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    @Query("""
            SELECT DISTINCT r
            FROM Reservation r
            LEFT JOIN FETCH r.items i
          LEFT JOIN FETCH i.medicament
            LEFT JOIN FETCH r.pharmacie
            LEFT JOIN FETCH r.ordonnance
            WHERE r.patient.id = :patientId
            ORDER BY r.createdAt DESC
            """)
// Loads all reservations of one patient with nested item details.
    List<Reservation> findAllByPatientIdWithDetails(@Param("patientId") Long patientId);

    @Query("""
            SELECT DISTINCT r
            FROM Reservation r
            LEFT JOIN FETCH r.items i
            LEFT JOIN FETCH i.medicament
            LEFT JOIN FETCH r.pharmacie
            LEFT JOIN FETCH r.ordonnance
            WHERE r.id = :reservationId
              AND r.patient.id = :patientId
            """)
// Loads one reservation by patient and reservation identifiers.
    Optional<Reservation> findByIdAndPatientIdWithDetails(
            @Param("reservationId") Long reservationId,
            @Param("patientId") Long patientId
    );

        @Query("""
          SELECT DISTINCT r
          FROM Reservation r
          LEFT JOIN FETCH r.items i
          LEFT JOIN FETCH i.medicament
          LEFT JOIN FETCH r.pharmacie
          LEFT JOIN FETCH r.ordonnance
          WHERE r.pharmacie.id = :pharmacieId
          ORDER BY r.createdAt DESC
          """)
    // Loads all reservations of one pharmacy with nested item details.
        List<Reservation> findAllByPharmacieIdWithDetails(@Param("pharmacieId") Long pharmacieId);

        @Query("""
          SELECT DISTINCT r
          FROM Reservation r
          LEFT JOIN FETCH r.items i
          LEFT JOIN FETCH i.medicament
          LEFT JOIN FETCH r.pharmacie
          LEFT JOIN FETCH r.ordonnance
          WHERE r.id = :reservationId
            AND r.pharmacie.id = :pharmacieId
          """)
    // Loads one reservation by pharmacy and reservation identifiers.
        Optional<Reservation> findByIdAndPharmacieIdWithDetails(
          @Param("reservationId") Long reservationId,
          @Param("pharmacieId") Long pharmacieId
        );
}


