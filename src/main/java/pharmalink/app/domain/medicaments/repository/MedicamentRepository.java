package pharmalink.app.domain.medicaments.repository;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import pharmalink.app.domain.medicaments.model.FormeMedicament;
import pharmalink.app.domain.medicaments.model.Medicament;

// Repository d acces aux medicaments du referentiel global.
@Repository
public interface MedicamentRepository extends JpaRepository<Medicament, Long>, JpaSpecificationExecutor<Medicament> {

    // Recherche un medicament existant pour eviter les doublons dans le referentiel.
    @Query("""
            select m
            from Medicament m
            where lower(m.nomCommercial) = lower(:nomCommercial)
              and lower(m.dci) = lower(:dci)
              and lower(m.dosage) = lower(:dosage)
              and m.forme = :forme
              and lower(m.laboratoire) = lower(:laboratoire)
              and (
                    (:uniteDosage is null and m.uniteDosage is null)
                    or lower(coalesce(m.uniteDosage, '')) = lower(coalesce(:uniteDosage, ''))
                  )
            order by m.id asc
            """)
    List<Medicament> findExistingMedicaments(
            @Param("nomCommercial") String nomCommercial,
            @Param("dci") String dci,
            @Param("dosage") String dosage,
            @Param("uniteDosage") String uniteDosage,
            @Param("forme") FormeMedicament forme,
            @Param("laboratoire") String laboratoire
    );

    // Retourne les médicaments partageant la meme DCI pour de futures suggestions.
    List<Medicament> findByDciIgnoreCase(String dci);

    // Recherche les médicaments selon le contrat front actuel.
    default List<Medicament> search(String query, FormeMedicament forme, String dosageAmount, String dosageUnit) {
        Specification<Medicament> specification = Specification.where(null);

        if (query != null) {
            String loweredQuery = "%" + query.toLowerCase(Locale.ROOT) + "%";
            specification = specification.and((root, ignored, builder) -> builder.or(
                    builder.like(builder.lower(root.get("nomCommercial")), loweredQuery),
                    builder.like(builder.lower(builder.coalesce(root.get("dci"), "")), loweredQuery)
            ));
        }

        if (forme != null) {
            specification = specification.and((root, ignored, builder) -> builder.equal(root.get("forme"), forme));
        }

        if (dosageAmount != null) {
            String loweredDosageAmount = dosageAmount.toLowerCase(Locale.ROOT);
            specification = specification.and((root, ignored, builder) -> builder.equal(
                    builder.lower(builder.coalesce(root.get("dosage"), "")),
                    loweredDosageAmount
            ));
        }

        if (dosageUnit != null) {
            String loweredDosageUnit = dosageUnit.toLowerCase(Locale.ROOT);
            specification = specification.and((root, ignored, builder) -> builder.or(
                    builder.equal(
                            builder.lower(builder.coalesce(root.get("uniteDosage"), "")),
                            loweredDosageUnit
                    ),
                    builder.isNull(root.get("uniteDosage"))
            ));
        }

        return findAll(specification, Sort.by(Sort.Direction.ASC, "nomCommercial"));
    }
}
