package pharmalink.app.domain.notifications.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pharmalink.app.domain.notifications.model.NotificationPharmacie;
import pharmalink.app.domain.notifications.model.TypeNotificationPharmacie;

@Repository
// Provides persistence operations for pharmacy notifications.
public interface NotificationPharmacieRepository extends JpaRepository<NotificationPharmacie, Long> {

    // Loads all notifications of one pharmacy ordered by newest first.
    List<NotificationPharmacie> findByPharmacieIdOrderByCreatedAtDesc(Long pharmacieId);

    // Loads one notification by identifier and pharmacy ownership.
    Optional<NotificationPharmacie> findByIdAndPharmacieId(Long id, Long pharmacieId);

    // Loads all unread notifications of one pharmacy.
    List<NotificationPharmacie> findByPharmacieIdAndReadFalse(Long pharmacieId);

    // Counts unread notifications of one pharmacy.
    long countByPharmacieIdAndReadFalse(Long pharmacieId);

    // Deletes reservation-linked pharmacy notifications.
    void deleteByPharmacieIdAndReferenceIdAndTypeIn(
            Long pharmacieId,
            Long referenceId,
            Collection<TypeNotificationPharmacie> types
    );
}
