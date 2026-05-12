package pharmalink.app.features.statistics.dto;

// Cellule de matrice reclamations : statut x role source.
public record BiReclamationCellResponse(
    String sourceRole,
    String status,
    long count
) {}
