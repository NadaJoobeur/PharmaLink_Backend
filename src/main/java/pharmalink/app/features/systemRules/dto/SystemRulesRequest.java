package pharmalink.app.features.systemRules.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

// Transporte les valeurs modifiables des regles systeme.
public record SystemRulesRequest(

        @NotNull(message = "Le rayon minimal est obligatoire")
        @Min(value = 0, message = "Le rayon minimal doit etre superieur ou egal a 0")
        Integer minRayonKm,

        @NotNull(message = "Le rayon maximal est obligatoire")
        @Min(value = 1, message = "Le rayon maximal doit etre superieur ou egal a 1")
        Integer maxRayonKm,

        @NotNull(message = "La limite de resultats est obligatoire")
        @Min(value = 1, message = "La limite de resultats doit etre superieure ou egale a 1")
        Integer limiteResultatsPharmacies
) {
}
