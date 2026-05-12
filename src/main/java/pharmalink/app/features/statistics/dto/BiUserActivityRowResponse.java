package pharmalink.app.features.statistics.dto;

// Ligne d activite utilisateur agregee par role pour le cockpit BI admin.
public record BiUserActivityRowResponse(
    String role,
    String label,
    long total,
    long active,
    long inactive,
    int activeRate
) {}
