package pharmalink.app.domain.reservations.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pharmalink.app.domain.reservations.model.Reservation;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    @Query("""
            SELECT DISTINCT r FROM Reservation r
            LEFT JOIN FETCH r.items i
            LEFT JOIN FETCH i.medicament
            LEFT JOIN FETCH r.patient
            LEFT JOIN FETCH r.pharmacie
            LEFT JOIN FETCH r.ordonnance
            ORDER BY r.createdAt DESC
            """)
    // Charge toutes les réservations du système — réservée à la vue admin.
    List<Reservation> findAllWithDetails();

    @Query("""
            SELECT DISTINCT r FROM Reservation r
            LEFT JOIN FETCH r.items i
            LEFT JOIN FETCH i.medicament
            LEFT JOIN FETCH r.patient
            LEFT JOIN FETCH r.pharmacie
            LEFT JOIN FETCH r.ordonnance
            WHERE r.patient.id = :patientId
            ORDER BY r.createdAt DESC
            """)
    // Charge toutes les réservations d'un patient avec leurs lignes médicament.
    List<Reservation> findAllByPatientIdWithDetails(@Param("patientId") Long patientId);

    @Query("""
            SELECT DISTINCT r FROM Reservation r
            LEFT JOIN FETCH r.items i
            LEFT JOIN FETCH i.medicament
            LEFT JOIN FETCH r.patient
            LEFT JOIN FETCH r.pharmacie
            LEFT JOIN FETCH r.ordonnance
            WHERE r.id = :reservationId AND r.patient.id = :patientId
            """)
    // Charge une réservation par identifiant patient et réservation.
    Optional<Reservation> findByIdAndPatientIdWithDetails(
            @Param("reservationId") Long reservationId,
            @Param("patientId")     Long patientId
    );

    @Query("""
            SELECT DISTINCT r FROM Reservation r
            LEFT JOIN FETCH r.items i
            LEFT JOIN FETCH i.medicament
            LEFT JOIN FETCH r.patient
            LEFT JOIN FETCH r.pharmacie
            LEFT JOIN FETCH r.ordonnance
            WHERE r.pharmacie.id = :pharmacieId
            ORDER BY r.createdAt DESC
            """)
    // Charge toutes les réservations d'une pharmacie avec leurs lignes médicament.
    List<Reservation> findAllByPharmacieIdWithDetails(@Param("pharmacieId") Long pharmacieId);

    @Query("""
            SELECT DISTINCT r FROM Reservation r
            LEFT JOIN FETCH r.items i
            LEFT JOIN FETCH i.medicament
            LEFT JOIN FETCH r.patient
            LEFT JOIN FETCH r.pharmacie
            LEFT JOIN FETCH r.ordonnance
            WHERE r.id = :reservationId AND r.pharmacie.id = :pharmacieId
            """)
    // Charge une réservation par identifiant pharmacie et réservation.
    Optional<Reservation> findByIdAndPharmacieIdWithDetails(
            @Param("reservationId") Long reservationId,
            @Param("pharmacieId")   Long pharmacieId
    );

    @Query("""
            SELECT DISTINCT r FROM Reservation r
            LEFT JOIN FETCH r.items i
            LEFT JOIN FETCH i.medicament
            LEFT JOIN FETCH r.patient
            LEFT JOIN FETCH r.pharmacie
            LEFT JOIN FETCH r.ordonnance
            WHERE r.id = :reservationId
            """)
    // Charge une réservation par identifiant — accès admin sans restriction de scope.
    Optional<Reservation> findByIdWithDetails(@Param("reservationId") Long reservationId);
}