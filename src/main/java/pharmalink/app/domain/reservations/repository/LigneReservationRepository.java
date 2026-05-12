package pharmalink.app.domain.reservations.repository;

import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pharmalink.app.domain.reservations.model.LigneReservation;
import pharmalink.app.domain.reservations.model.StatutReservation;

@Repository
// Agrège les lignes de réservation pour les statistiques BI admin.
public interface LigneReservationRepository extends JpaRepository<LigneReservation, Long> {

    @Query("""
        SELECT lr.medicament.nomCommercial,
               COUNT(DISTINCT lr.reservation.id),
               COALESCE(SUM(lr.quantity), 0),
               SUM(CASE WHEN lr.reservation.status = :statusRecuperee THEN 1L ELSE 0L END)
        FROM LigneReservation lr
        GROUP BY lr.medicament.nomCommercial
        ORDER BY COUNT(DISTINCT lr.reservation.id) DESC
    """)
    List<Object[]> findTopMedicaments(
        @Param("statusRecuperee") StatutReservation statusRecuperee,
        Pageable pageable
    );
}