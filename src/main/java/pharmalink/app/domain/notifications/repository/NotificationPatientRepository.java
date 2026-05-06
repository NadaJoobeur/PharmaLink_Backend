package pharmalink.app.domain.notifications.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pharmalink.app.domain.notifications.model.NotificationPatient;

@Repository
// Provides persistence operations for patient notifications.
public interface NotificationPatientRepository extends JpaRepository<NotificationPatient, Long> {

    // Loads all notifications of one patient ordered by newest first.
    List<NotificationPatient> findByPatientIdOrderByCreatedAtDesc(Long patientId);

    // Loads one notification by identifier and patient ownership.
    Optional<NotificationPatient> findByIdAndPatientId(Long id, Long patientId);

    // Loads all unread notifications of one patient — used by markAllRead.
    List<NotificationPatient> findByPatientIdAndReadFalse(Long patientId);

    // Counts unread notifications of one patient.
    long countByPatientIdAndReadFalse(Long patientId);

    // Deletes all notifications linked to one reservation.
    void deleteByReservationId(Long reservationId);
}
