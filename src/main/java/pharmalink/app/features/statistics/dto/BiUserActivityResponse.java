package pharmalink.app.features.statistics.dto;

import java.util.List;

// Conteneur BI de l activite utilisateurs pour la carte admin.
public record BiUserActivityResponse(
    List<BiUserActivityRowResponse> rows,
    long grandTotal,
    long grandActive,
    int globalActiveRate
) {}
