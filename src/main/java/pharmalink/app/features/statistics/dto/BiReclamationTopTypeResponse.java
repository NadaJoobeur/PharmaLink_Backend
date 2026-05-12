package pharmalink.app.features.statistics.dto;

// Motif de reclamation le plus frequent.
public record BiReclamationTopTypeResponse(
    String claimType,
    long count
) {}
