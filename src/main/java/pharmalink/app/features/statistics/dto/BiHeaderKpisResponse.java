package pharmalink.app.features.statistics.dto;

// KPIs d en tete du cockpit BI admin.
public record BiHeaderKpisResponse(
    long networkSize,
    long networkTotal,
    int activationRate,
    long totalReservations,
    int confirmationRate,
    int expirationRate,
    int avgConfirmationMinutes
) {}
