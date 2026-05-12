package pharmalink.app.features.statistics.dto;

// Projection BI — médicament le plus demandé avec taux de récupération.
public record BiTopMedicamentResponse(
    String name,
    long demandCount,
    long totalQuantity,
    int fulfillmentRate
) {}