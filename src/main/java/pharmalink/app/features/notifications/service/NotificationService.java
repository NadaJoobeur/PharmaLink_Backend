package pharmalink.app.features.notifications.service;

import java.util.List;
import pharmalink.app.features.notifications.dto.NotificationResponse;

// Declares notification use cases exposed through shared authenticated API.
public interface NotificationService {

    /** Returns notifications visible to the authenticated user. */
    List<NotificationResponse> getNotifications();

    /** Marks one notification as read for the authenticated user. */
    NotificationResponse markAsRead(String notificationId);

    /** Marks one notification as unread for the authenticated user. */
    NotificationResponse markAsUnread(String notificationId);

    /**
     * Marks all notifications as read for the authenticated user.
     */
    List<NotificationResponse> markAllAsRead();

    /**
     * Deletes one notification visible to the authenticated user.
     */
    List<NotificationResponse> deleteNotification(String notificationId);
}
