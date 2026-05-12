package pharmalink.app.features.statistics.dto;

// Total de reclamations pour un statut donne.
public record BiReclamationStatusTotalResponse(
    String status,
    String label,
    long count
) {}
