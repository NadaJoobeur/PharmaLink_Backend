package pharmalink.app.features.statistics.dto;

import java.util.List;

// Conteneur BI du flux de reservations.
public record BiReservationFlowResponse(
    List<BiReservationStatusBarResponse> bars,
    long total,
    int confirmationRate,
    int completionRate,
    int expirationRate,
    int refusalRate,
    int cancellationRate,
    int avgConfirmationMinutes
) {}
