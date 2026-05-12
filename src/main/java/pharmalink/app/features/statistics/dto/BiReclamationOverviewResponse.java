package pharmalink.app.features.statistics.dto;

import java.util.List;

// Conteneur BI de suivi des reclamations.
public record BiReclamationOverviewResponse(
    long total,
    long active,
    long resolved,
    int resolutionRate,
    int avgResponseHours,
    List<BiReclamationStatusTotalResponse> statusTotals,
    List<BiReclamationCellResponse> matrix,
    List<BiReclamationTopTypeResponse> topTypes
) {}
