package pharmalink.app.features.statistics.dto;

// Ligne territoriale BI par ville pour le cockpit admin.
public record BiCityCoverageResponse(
    String city,
    long pharmacyTotal,
    long pharmacyActive,
    long reservationCount,
    int completionRate
) {}
