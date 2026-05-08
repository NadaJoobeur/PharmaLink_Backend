package pharmalink.app.domain.notifications.model;

// Enumerates notification categories available for patient accounts.
public enum TypeNotification {
    INFO(null, false),
    RESERVATION(NotificationCategory.RESERVATION, true),
    ALERT(NotificationCategory.RECLAMATION, false);

    private final NotificationCategory category;
    private final boolean pushEligible;

    TypeNotification(NotificationCategory category, boolean pushEligible) {
        this.category = category;
        this.pushEligible = pushEligible;
    }

    // Returns the explicit business category when available.
    public NotificationCategory getCategory() {
        return category;
    }

    // Returns whether this type can be sent as Web Push.
    public boolean isPushEligible() {
        return pushEligible;
    }
}
