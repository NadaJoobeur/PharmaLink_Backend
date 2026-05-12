package pharmalink.app.features.statistics.dto;

import java.util.List;

// Conteneur BI du cycle de vie reseau pharmacie.
public record BiPharmacyFunnelResponse(
    List<BiPharmacyFunnelStepResponse> steps,
    BiPharmacySignalsResponse signals
) {}
