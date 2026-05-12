package pharmalink.app.features.statistics.dto;

// Etape du funnel pharmacie dans le cockpit BI.
public record BiPharmacyFunnelStepResponse(
    String status,
    String label,
    long count,
    int share
) {}
