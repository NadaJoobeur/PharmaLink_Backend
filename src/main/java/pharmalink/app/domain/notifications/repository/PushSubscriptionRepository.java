package pharmalink.app.domain.notifications.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pharmalink.app.domain.notifications.model.PushSubscription;

@Repository
// Provides persistence operations for browser push subscriptions.
public interface PushSubscriptionRepository extends JpaRepository<PushSubscription, Long> {

    // Loads one subscription by its unique push endpoint.
    Optional<PushSubscription> findByEndpoint(String endpoint);

    // Loads all subscriptions of one user ordered by newest activity first.
    List<PushSubscription> findByUtilisateurIdOrderByLastSeenAtDescCreatedAtDesc(Long utilisateurId);

    // Loads active subscriptions of one user ordered by newest activity first.
    List<PushSubscription> findByUtilisateurIdAndEnabledTrueOrderByLastSeenAtDescCreatedAtDesc(Long utilisateurId);

    // Loads active subscriptions of multiple users ordered by newest activity first.
    List<PushSubscription> findByUtilisateurIdInAndEnabledTrueOrderByLastSeenAtDescCreatedAtDesc(
            List<Long> utilisateurIds
    );

    // Loads one subscription by current user and endpoint.
    Optional<PushSubscription> findByUtilisateurIdAndEndpoint(Long utilisateurId, String endpoint);

    // Checks whether one endpoint is already linked to a user.
    boolean existsByUtilisateurIdAndEndpoint(Long utilisateurId, String endpoint);

    // Deletes one subscription by current user and endpoint.
    long deleteByUtilisateurIdAndEndpoint(Long utilisateurId, String endpoint);

    // Deletes all subscriptions linked to one user.
    long deleteByUtilisateurId(Long utilisateurId);
}
