package pharmalink.app.features.statistics.dto;

// Barre de repartition des reservations par statut.
public record BiReservationStatusBarResponse(
    String status,
    String label,
    long count,
    int share,
    String tone
) {}
