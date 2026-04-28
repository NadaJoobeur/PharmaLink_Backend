package pharmalink.app.features.notifications.service;

import java.util.List;
import pharmalink.app.features.notifications.dto.NotificationResponse;

// Declares notification use cases exposed through shared authenticated API.
public interface NotificationService {

    /** Returns notifications visible to the authenticated user. */
    List<NotificationResponse> getNotifications();

    /** Marks one notification as read for the authenticated user. */
    NotificationResponse markAsRead(String notificationId);

    /** Marks all notifications as read for the authenticated user. */
    void markAllRead();

    /** Deletes one notification for the authenticated user. */
    void delete(String notificationId);
}
