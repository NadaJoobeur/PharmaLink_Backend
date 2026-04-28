package pharmalink.app.domain.notifications.model;

// Enumerates notification categories available for pharmacy staff.
public enum TypeNotificationPharmacie {
    STOCK_FAIBLE,
    STOCK_RUPTURE,
    RESERVATION_EN_ATTENTE,
    RESERVATION_CONFIRMEE,
    RESERVATION_EXPIREE,
    RESERVATION_ANNULEE,
    RECLAMATION
}