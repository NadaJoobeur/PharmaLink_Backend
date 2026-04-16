package pharmalink.app.domain.ordonnances.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pharmalink.app.domain.ordonnances.model.Ordonnance;

@Repository
// Provides ordonnance persistence methods.
public interface OrdonnanceRepository extends JpaRepository<Ordonnance, Long> {

    @Query("""
            SELECT DISTINCT o
            FROM Ordonnance o
                        LEFT JOIN FETCH o.medicamentExtraits
            WHERE o.id = :ordonnanceId
              AND o.patient.id = :patientId
            """)
// Loads one ordonnance with extraction details and ownership check.
    Optional<Ordonnance> findByIdAndPatientIdWithDetails(
            @Param("ordonnanceId") Long ordonnanceId,
            @Param("patientId") Long patientId
    );

// Lists ordonnances belonging to one patient ordered by recency.
    List<Ordonnance> findByPatientIdOrderByCreatedAtDesc(Long patientId);
}


