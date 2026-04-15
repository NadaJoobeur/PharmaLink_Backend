package pharmalink.app.domain.medicaments.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import pharmalink.app.domain.medicaments.model.FormeGalenique;
import pharmalink.app.domain.medicaments.model.Medicament;

// Repository d acces aux medicaments du referentiel global.
@Repository
public interface MedicamentRepository extends JpaRepository<Medicament, Long> {

    // Recherche un medicament existant pour eviter les doublons dans le referentiel.
    @Query("""
            select m
            from Medicament m
            where lower(m.nomCommercial) = lower(:nomCommercial)
              and lower(m.dci) = lower(:dci)
              and lower(m.dosage) = lower(:dosage)
              and m.forme = :forme
              and lower(m.laboratoire) = lower(:laboratoire)
            """)
    Optional<Medicament> findExistingMedicament(
            @Param("nomCommercial") String nomCommercial,
            @Param("dci") String dci,
            @Param("dosage") String dosage,
            @Param("forme") FormeGalenique forme,
            @Param("laboratoire") String laboratoire
    );

    // Retourne les medicaments partageant la meme DCI pour de futures suggestions.
    List<Medicament> findByDciIgnoreCase(String dci);
}
