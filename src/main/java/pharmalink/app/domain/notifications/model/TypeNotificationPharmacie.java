package pharmalink.app.domain.notifications.model;

// Enumerates notification categories available for pharmacy staff.
public enum TypeNotificationPharmacie {
    STOCK_FAIBLE(NotificationCategory.STOCK, true),
    STOCK_RUPTURE(NotificationCategory.STOCK, true),
    RESERVATION_EN_ATTENTE(NotificationCategory.RESERVATION, true),
    RESERVATION_CONFIRMEE(NotificationCategory.RESERVATION, true),
    RESERVATION_EXPIREE(NotificationCategory.RESERVATION, true),
    RESERVATION_ANNULEE(NotificationCategory.RESERVATION, true),
    APPROVISIONNEMENT_EN_ATTENTE(NotificationCategory.APPROVISIONNEMENT, true),
    RECLAMATION(NotificationCategory.RECLAMATION, true);

    private final NotificationCategory category;
    private final boolean pushEligible;

    TypeNotificationPharmacie(NotificationCategory category, boolean pushEligible) {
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