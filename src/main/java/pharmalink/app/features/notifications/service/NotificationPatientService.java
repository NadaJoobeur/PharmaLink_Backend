package pharmalink.app.features.notifications.service;

import java.util.List;
import pharmalink.app.features.notifications.dto.NotificationPatientResponse;

// Declares patient notification use cases.
public interface NotificationPatientService {

    /**
     * Returns notifications for the authenticated patient.
     */
    List<NotificationPatientResponse> getNotifications();

    /**
     * Marks one notification as read for the authenticated patient.
     */
    NotificationPatientResponse markAsRead(String notificationId);
}


