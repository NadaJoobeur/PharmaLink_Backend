package pharmalink.app.features.systemRules.dto;

// Transporte les regles systeme exposees au frontend.
public record SystemRulesResponse(
        Long id,
        Integer minRayonKm,
        Integer maxRayonKm,
        Integer limiteResultatsPharmacies
) {
}
