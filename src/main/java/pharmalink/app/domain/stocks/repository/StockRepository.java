package pharmalink.app.domain.stocks.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import pharmalink.app.domain.stocks.model.Stock;

// Repository d acces aux stocks des pharmacies.
@Repository
public interface StockRepository extends JpaRepository<Stock, Long> {

    // Retourne tous les stocks d une pharmacie avec leur medicament charge.
    @Query("""
            select s
            from Stock s
            join fetch s.medicament m
            where s.pharmacie.id = :pharmacieId
            order by s.dateMaj desc
            """)
    List<Stock> findByPharmacieIdWithMedicament(@Param("pharmacieId") Long pharmacieId);

    // Verifie si une pharmacie possede deja un stock pour ce medicament.
    boolean existsByPharmacieIdAndMedicamentId(Long pharmacieId, Long medicamentId);

    // Retourne le stock d un medicament pour une pharmacie donnee.
    Optional<Stock> findByPharmacieIdAndMedicamentId(Long pharmacieId, Long medicamentId);

    // Retourne un stock precis d une pharmacie avec son medicament charge.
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

    // Recherche les stocks d une pharmacie par nom commercial, DCI ou laboratoire.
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

    // Retourne uniquement les stocks en rupture ou en stock faible pour une pharmacie.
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
