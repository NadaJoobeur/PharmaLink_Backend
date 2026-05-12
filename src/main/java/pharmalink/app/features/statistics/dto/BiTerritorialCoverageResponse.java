package pharmalink.app.features.statistics.dto;

import java.util.List;

// Conteneur BI de couverture territoriale pour la carte admin.
public record BiTerritorialCoverageResponse(
    List<BiCityCoverageResponse> cities,
    long maxReservations,
    int cityCount,
    long underTension
) {}
