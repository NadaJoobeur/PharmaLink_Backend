package pharmalink.app.domain.stocks.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pharmalink.app.domain.pharmacies.model.StatutPharmacie;
import pharmalink.app.domain.stocks.model.Stock;

@Repository
// Provides stock queries used by pharmacy management and patient search.
public interface StockRepository extends JpaRepository<Stock, Long> {

    // Returns all stock rows of one pharmacy with medication details loaded.
    @Query("""
            select s
            from Stock s
            join fetch s.medicament m
            where s.pharmacie.id = :pharmacieId
            order by s.dateMaj desc
            """)
    List<Stock> findByPharmacieIdWithMedicament(@Param("pharmacieId") Long pharmacieId);

    // Returns all stock rows of one pharmacy with pharmacy and medication details loaded.
    @Query("""
            select s
            from Stock s
            join fetch s.pharmacie p
            join fetch s.medicament m
            where p.id = :pharmacieId
            order by s.dateMaj desc
            """)
    List<Stock> findByPharmacieIdWithPharmacieAndMedicament(@Param("pharmacieId") Long pharmacieId);

    // Returns available stock rows for selected pharmacies and selected medications.
    @Query("""
            select s
            from Stock s
            join fetch s.pharmacie p
            join fetch s.medicament m
            where p.id in :pharmacyIds
              and m.id in :medicationIds
              and s.quantite > 0
            """)
    List<Stock> findAvailableStocks(
            @Param("pharmacyIds") Collection<Long> pharmacyIds,
            @Param("medicationIds") Collection<Long> medicationIds
    );

    // Returns medication ids that are currently available in at least one active pharmacy.
    @Query("""
            select distinct m.id
            from Stock s
            join s.pharmacie p
            join s.medicament m
            where s.quantite > 0
              and p.statut = :activeStatus
            """)
    Set<Long> findAvailableMedicationIdsInActivePharmacies(@Param("activeStatus") StatutPharmacie activeStatus);

    // Checks whether one pharmacy already has a stock row for one medication.
    boolean existsByPharmacieIdAndMedicamentId(Long pharmacieId, Long medicamentId);

    // Returns one stock row for a pharmacy and a medication.
    Optional<Stock> findByPharmacieIdAndMedicamentId(Long pharmacieId, Long medicamentId);

    // Locks one stock row before changing its quantity.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select s
            from Stock s
            where s.pharmacie.id = :pharmacieId
              and s.medicament.id = :medicamentId
            """)
    Optional<Stock> findByPharmacieIdAndMedicamentIdForUpdate(
            @Param("pharmacieId") Long pharmacieId,
            @Param("medicamentId") Long medicamentId
    );

    // Returns one stock row of a pharmacy with medication details loaded.
    @Query("""
            select s
            from Stock s
            join fetch s.medicament m
            where s.id = :stockId
              and s.pharmacie.id = :pharmacieId
            """)
    Optional<Stock> findByIdAndPharmacieIdWithMedicament(
            @Param("stockId") Long stockId,
            @Param("pharmacieId") Long pharmacieId
    );

    // Deletes one owned stock row directly and returns the number of removed rows.
    @Modifying
    @Query("""
            delete
            from Stock s
            where s.id = :stockId
              and s.pharmacie.id = :pharmacieId
            """)
    int deleteOwnedStock(
            @Param("stockId") Long stockId,
            @Param("pharmacieId") Long pharmacieId
    );

    // Searches pharmacy stock by commercial name, DCI or laboratory.
    @Query("""
            select s
            from Stock s
            join fetch s.medicament m
            where s.pharmacie.id = :pharmacieId
              and (
                  lower(m.nomCommercial) like lower(concat('%', :search, '%'))
                  or lower(m.dci) like lower(concat('%', :search, '%'))
                  or lower(m.laboratoire) like lower(concat('%', :search, '%'))
              )
            order by s.dateMaj desc
            """)
    List<Stock> searchByPharmacie(
            @Param("pharmacieId") Long pharmacieId,
            @Param("search") String search
    );

    // Returns out-of-stock or low-stock rows for one pharmacy.
    @Query("""
            select s
            from Stock s
            join fetch s.medicament m
            where s.pharmacie.id = :pharmacieId
              and (
                  s.quantite = 0
                  or s.quantite < s.seuilAlerte
              )
            order by
              case when s.quantite = 0 then 0 else 1 end,
              s.quantite asc,
              s.dateMaj desc
            """)
    List<Stock> findAlertStocksByPharmacieIdWithMedicament(@Param("pharmacieId") Long pharmacieId);
}
