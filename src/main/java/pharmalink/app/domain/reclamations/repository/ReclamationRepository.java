package pharmalink.app.domain.reclamations.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pharmalink.app.domain.reclamations.model.Reclamation;
import pharmalink.app.domain.reclamations.model.RoleSourceReclamation;

@Repository
// Provides persistence operations for reclamations.
public interface ReclamationRepository extends JpaRepository<Reclamation, Long> {

    // Returns reclamations by sender email ordered from newest to oldest.
    List<Reclamation> findBySenderEmailIgnoreCaseOrderByCreatedAtDesc(String senderEmail);

    // Returns one reclamation owned by the given sender.
    Optional<Reclamation> findByIdAndSenderEmailIgnoreCase(Long id, String senderEmail);

    // Returns staff-originated reclamations linked to one pharmacy ordered from newest to oldest.
    List<Reclamation> findByPharmacieIdAndSourceRoleInOrderByCreatedAtDesc(
            Long pharmacieId,
            Collection<RoleSourceReclamation> sourceRoles
    );

    // Returns one staff-originated reclamation visible to one pharmacy.
    Optional<Reclamation> findByIdAndPharmacieIdAndSourceRoleIn(
            Long id,
            Long pharmacieId,
            Collection<RoleSourceReclamation> sourceRoles
    );

    // Returns all reclamations ordered from newest to oldest.
    List<Reclamation> findAllByOrderByCreatedAtDesc();
}
