package pharmalink.app.domain.notifications.model;

// Enumerates notification types available for patient-facing flows.
public enum TypeNotification {
    INFO(null, false),
    RESERVATION(NotificationCategory.RESERVATION, true),
    ALERT(NotificationCategory.RECLAMATION, true),
    APPROVISIONNEMENT(NotificationCategory.APPROVISIONNEMENT, true);

    private final NotificationCategory category;
    private final boolean pushEligible;

    TypeNotification(NotificationCategory category, boolean pushEligible) {
        this.category = category;
        this.pushEligible = pushEligible;
    }

    public NotificationCategory getCategory() {
        return category;
    }

    public boolean isPushEligible() {
        return pushEligible;
    }
}