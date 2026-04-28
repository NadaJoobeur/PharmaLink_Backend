package pharmalink.app.domain.notifications.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pharmalink.app.domain.notifications.model.NotificationPharmacie;

@Repository
// Provides persistence operations for pharmacy notifications.
public interface NotificationPharmacieRepository extends JpaRepository<NotificationPharmacie, Long> {

    List<NotificationPharmacie> findByPharmacieIdOrderByCreatedAtDesc(Long pharmacieId);

    Optional<NotificationPharmacie> findByIdAndPharmacieId(Long id, Long pharmacieId);

    List<NotificationPharmacie> findByPharmacieIdAndReadFalse(Long pharmacieId);
}