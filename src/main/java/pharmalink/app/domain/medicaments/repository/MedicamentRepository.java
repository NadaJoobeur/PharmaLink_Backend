package pharmalink.app.domain.medicaments.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pharmalink.app.domain.medicaments.model.Medicament;
import pharmalink.app.domain.medicaments.model.FormeMedicament;

@Repository
// Provides data access operations for medications.
public interface MedicamentRepository extends JpaRepository<Medicament, Long> {

    @Query("""
            SELECT m
            FROM Medicament m
            WHERE (:query IS NULL
                    OR LOWER(m.name) LIKE LOWER(CONCAT('%', :query, '%'))
                    OR LOWER(COALESCE(m.dci, '')) LIKE LOWER(CONCAT('%', :query, '%')))
              AND (:form IS NULL OR m.form = :form)
              AND (:dosageAmount IS NULL OR LOWER(COALESCE(m.dosageAmount, '')) = LOWER(:dosageAmount))
              AND (:dosageUnit IS NULL OR LOWER(m.dosageUnit) = LOWER(:dosageUnit))
            ORDER BY m.name ASC
            """)
// Searches medications according to patient search filters.
    List<Medicament> search(
            @Param("query") String query,
            @Param("form") FormeMedicament form,
            @Param("dosageAmount") String dosageAmount,
            @Param("dosageUnit") String dosageUnit
    );
}


