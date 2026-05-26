package pharmalink.app.domain.notifications.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pharmalink.app.domain.notifications.model.NotificationUtilisateur;

@Repository
// Provides persistence operations for account-level notifications.
public interface NotificationUtilisateurRepository extends JpaRepository<NotificationUtilisateur, Long> {

// Loads all notifications of one account ordered by newest first.
    List<NotificationUtilisateur> findByUtilisateurIdOrderByCreatedAtDesc(Long utilisateurId);

// Loads one notification by identifier and account ownership.
    Optional<NotificationUtilisateur> findByIdAndUtilisateurId(Long id, Long utilisateurId);
// Deletes one notification by identifier and account ownership.
void deleteByUtilisateurIdAndReservationIdAndType(Long utilisateurId, Long reservationId, pharmalink.app.domain.notifications.model.TypeNotification type);

// Deletes all notifications of one account.
void deleteByUtilisateurId(Long utilisateurId);

}
