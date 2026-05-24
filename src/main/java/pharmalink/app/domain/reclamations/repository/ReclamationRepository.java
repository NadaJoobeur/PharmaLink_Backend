package pharmalink.app.domain.reclamations.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pharmalink.app.domain.reclamations.model.Reclamation;

@Repository
// Provides persistence operations for reclamations.
public interface ReclamationRepository extends JpaRepository<Reclamation, Long> {

    // Legacy fallback for old rows that still rely on sender email.
    List<Reclamation> findBySenderEmailIgnoreCaseOrderByCreatedAtDesc(String senderEmail);

    // Main ownership-based lookup for new rows.
    List<Reclamation> findBySenderUserIdOrderByCreatedAtDesc(Long senderUserId);

    // Temporary mixed lookup during migration period.
    List<Reclamation> findBySenderUserIdOrSenderEmailIgnoreCaseOrderByCreatedAtDesc(
            Long senderUserId,
            String senderEmail
    );

    // Legacy fallback for one row by sender email.
    Optional<Reclamation> findByIdAndSenderEmailIgnoreCase(Long id, String senderEmail);

    // Main ownership-based lookup for one row.
    Optional<Reclamation> findByIdAndSenderUserId(Long id, Long senderUserId);

    // Returns all reclamations ordered from newest to oldest.
    List<Reclamation> findAllByOrderByCreatedAtDesc();

    // Detaches one deleted account while keeping sender snapshots for audit/history.
    @Modifying
    @Query("update Reclamation r set r.senderUser = null where r.senderUser.id = :userId")
    int clearSenderUserBySenderUserId(@Param("userId") Long userId);
}
