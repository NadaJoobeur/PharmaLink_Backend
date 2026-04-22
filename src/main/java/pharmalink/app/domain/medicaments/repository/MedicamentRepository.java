package pharmalink.app.domain.medicaments.repository;

import java.util.Locale;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.domain.Specification;
import pharmalink.app.domain.medicaments.model.Medicament;
import pharmalink.app.domain.medicaments.model.FormeMedicament;

@Repository
// Provides data access operations for medications.
public interface MedicamentRepository extends JpaRepository<Medicament, Long>, JpaSpecificationExecutor<Medicament> {

// Searches medications according to patient search filters.
        default List<Medicament> search(String query, FormeMedicament form, String dosageAmount, String dosageUnit) {
                Specification<Medicament> specification = Specification.where(null);

                if (query != null) {
                        String loweredQuery = '%' + query.toLowerCase(Locale.ROOT) + '%';
                        specification = specification.and((root, ignored, builder) -> builder.or(
                                        builder.like(builder.lower(root.get("name")), loweredQuery),
                                        builder.like(builder.lower(builder.coalesce(root.get("dci"), "")), loweredQuery)
                        ));
                }

                if (form != null) {
                        specification = specification.and((root, ignored, builder) -> builder.equal(root.get("form"), form));
                }

                if (dosageAmount != null) {
                        String loweredDosageAmount = dosageAmount.toLowerCase(Locale.ROOT);
                        specification = specification.and((root, ignored, builder) -> builder.equal(
                                        builder.lower(builder.coalesce(root.get("dosageAmount"), "")),
                                        loweredDosageAmount
                        ));
                }

                if (dosageUnit != null) {
                        String loweredDosageUnit = dosageUnit.toLowerCase(Locale.ROOT);
                        specification = specification.and((root, ignored, builder) -> builder.equal(
                                        builder.lower(root.get("dosageUnit")),
                                        loweredDosageUnit
                        ));
                }

                return findAll(specification, Sort.by(Sort.Direction.ASC, "name"));
        }
}


