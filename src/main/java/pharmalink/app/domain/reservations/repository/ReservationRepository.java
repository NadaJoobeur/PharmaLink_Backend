package pharmalink.app.domain.reservations.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pharmalink.app.domain.reservations.model.Reservation;
import pharmalink.app.domain.reservations.model.StatutReservation;

@Repository
// Charge et verrouille les reservations selon le scope metier.
public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    // Charge toutes les reservations avec leurs details.
    @Query("""
            SELECT DISTINCT r FROM Reservation r
            LEFT JOIN FETCH r.items i
            LEFT JOIN FETCH i.medicament
            LEFT JOIN FETCH r.patient
            LEFT JOIN FETCH r.pharmacie
            LEFT JOIN FETCH r.ordonnance
            ORDER BY r.createdAt DESC
            """)
    List<Reservation> findAllWithDetails();

    // Charge toutes les reservations d un patient avec leurs details.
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
    List<Reservation> findAllByPatientIdWithDetails(@Param("patientId") Long patientId);

    // Charge une reservation d un patient avec ses details.
    @Query("""
            SELECT DISTINCT r FROM Reservation r
            LEFT JOIN FETCH r.items i
            LEFT JOIN FETCH i.medicament
            LEFT JOIN FETCH r.patient
            LEFT JOIN FETCH r.pharmacie
            LEFT JOIN FETCH r.ordonnance
            WHERE r.id = :reservationId AND r.patient.id = :patientId
            """)
    Optional<Reservation> findByIdAndPatientIdWithDetails(
            @Param("reservationId") Long reservationId,
            @Param("patientId") Long patientId
    );

    // Charge toutes les reservations d une pharmacie avec leurs details.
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
    List<Reservation> findAllByPharmacieIdWithDetails(@Param("pharmacieId") Long pharmacieId);

    // Charge une reservation d une pharmacie avec ses details.
    @Query("""
            SELECT DISTINCT r FROM Reservation r
            LEFT JOIN FETCH r.items i
            LEFT JOIN FETCH i.medicament
            LEFT JOIN FETCH r.patient
            LEFT JOIN FETCH r.pharmacie
            LEFT JOIN FETCH r.ordonnance
            WHERE r.id = :reservationId AND r.pharmacie.id = :pharmacieId
            """)
    Optional<Reservation> findByIdAndPharmacieIdWithDetails(
            @Param("reservationId") Long reservationId,
            @Param("pharmacieId") Long pharmacieId
    );

    // Charge une reservation par id avec ses details.
    @Query("""
            SELECT DISTINCT r FROM Reservation r
            LEFT JOIN FETCH r.items i
            LEFT JOIN FETCH i.medicament
            LEFT JOIN FETCH r.patient
            LEFT JOIN FETCH r.pharmacie
            LEFT JOIN FETCH r.ordonnance
            WHERE r.id = :reservationId
            """)
    Optional<Reservation> findByIdWithDetails(@Param("reservationId") Long reservationId);

    // Verrouille une reservation patient avec ses details.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT DISTINCT r FROM Reservation r
            LEFT JOIN FETCH r.items i
            LEFT JOIN FETCH i.medicament
            LEFT JOIN FETCH r.patient
            LEFT JOIN FETCH r.pharmacie
            LEFT JOIN FETCH r.ordonnance
            WHERE r.id = :reservationId AND r.patient.id = :patientId
            """)
    Optional<Reservation> findByIdAndPatientIdWithDetailsForUpdate(
            @Param("reservationId") Long reservationId,
            @Param("patientId") Long patientId
    );

    // Verrouille une reservation pharmacie avec ses details.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT DISTINCT r FROM Reservation r
            LEFT JOIN FETCH r.items i
            LEFT JOIN FETCH i.medicament
            LEFT JOIN FETCH r.patient
            LEFT JOIN FETCH r.pharmacie
            LEFT JOIN FETCH r.ordonnance
            WHERE r.id = :reservationId AND r.pharmacie.id = :pharmacieId
            """)
    Optional<Reservation> findByIdAndPharmacieIdWithDetailsForUpdate(
            @Param("reservationId") Long reservationId,
            @Param("pharmacieId") Long pharmacieId
    );

    // Charge et verrouille une reservation admin avec ses details.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT DISTINCT r FROM Reservation r
            LEFT JOIN FETCH r.items i
            LEFT JOIN FETCH i.medicament
            LEFT JOIN FETCH r.patient
            LEFT JOIN FETCH r.pharmacie
            LEFT JOIN FETCH r.ordonnance
            WHERE r.id = :reservationId
            """)
    Optional<Reservation> findByIdWithDetailsForUpdate(@Param("reservationId") Long reservationId);

    // Retourne les ids des reservations confirmees deja arrivees a echeance.
    @Query("""
            SELECT r.id
            FROM Reservation r
            WHERE r.status = :status
              AND r.expiresAt IS NOT NULL
              AND r.expiresAt <= :now
            ORDER BY r.id ASC
            """)
    List<Long> findIdsByStatusAndExpiresAtLessThanEqual(
            @Param("status") StatutReservation status,
            @Param("now") LocalDateTime now
    );
}
