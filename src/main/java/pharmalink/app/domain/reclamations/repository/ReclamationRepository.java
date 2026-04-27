package pharmalink.app.domain.reclamations.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pharmalink.app.domain.reclamations.model.Reclamation;

@Repository
// Provides persistence operations for reclamations.
public interface ReclamationRepository extends JpaRepository<Reclamation, Long> {

// Returns reclamations by sender email ordered from newest to oldest.
    List<Reclamation> findBySenderEmailIgnoreCaseOrderByCreatedAtDesc(String senderEmail);

// Returns all reclamations ordered from newest to oldest.
    List<Reclamation> findAllByOrderByCreatedAtDesc();
}


