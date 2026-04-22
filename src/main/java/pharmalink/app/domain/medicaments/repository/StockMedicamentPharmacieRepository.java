package pharmalink.app.domain.medicaments.repository;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pharmalink.app.domain.medicaments.model.StockMedicamentPharmacie;

@Repository
// Provides stock access by pharmacy and medication.
public interface StockMedicamentPharmacieRepository extends JpaRepository<StockMedicamentPharmacie, Long> {

    @Query("""
            SELECT s
            FROM StockMedicamentPharmacie s
            WHERE s.pharmacie.id IN :pharmacyIds
                            AND s.medicament.id IN :medicationIds
              AND s.availableQuantity > 0
            """)
// Returns stocks that are currently available for a pharmacy subset.
    List<StockMedicamentPharmacie> findAvailableStocks(
            @Param("pharmacyIds") Collection<Long> pharmacyIds,
            @Param("medicationIds") Collection<Long> medicationIds
    );

// Lists all stocks for a given pharmacy.
    List<StockMedicamentPharmacie> findByPharmacieId(Long pharmacieId);
}


