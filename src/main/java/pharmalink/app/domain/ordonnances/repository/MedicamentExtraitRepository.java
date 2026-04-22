package pharmalink.app.domain.ordonnances.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pharmalink.app.domain.ordonnances.model.MedicamentExtrait;

@Repository
// Provides extracted medication query methods.
public interface MedicamentExtraitRepository extends JpaRepository<MedicamentExtrait, Long> {

// Lists all extracted medications of a given ordonnance.
    List<MedicamentExtrait> findByOrdonnanceId(Long ordonnanceId);
}


