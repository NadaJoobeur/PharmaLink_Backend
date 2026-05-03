package pharmalink.app.domain.medicaments.model;

import pharmalink.app.common.exception.BadRequestException;

// Enumerates dosage units accepted in API contracts.
public enum UniteDosageMedicament {
    MG("mg"),
    UG("ug"),
    G("g"),
    ML("ml"),
    UI("UI"),
    PERCENT("%"),
    MG_PER_ML("mg/ml");

    private final String apiValue;

    UniteDosageMedicament(String apiValue) {
        this.apiValue = apiValue;
    }

    // Returns normalized API value for persistence and comparisons.
    public String toApiValue() {
        return apiValue;
    }

    // Parses and validates dosage unit from API input.
    public static String normalize(String value) {
        if (value == null || value.isBlank()) {
            return MG.apiValue;
        }

        for (UniteDosageMedicament unit : values()) {
            if (unit.apiValue.equalsIgnoreCase(value.trim())) {
                return unit.apiValue;
            }
        }

        throw new BadRequestException("Unsupported dosageUnit: " + value);
    }

    // Returns null when the search request does not specify a dosage unit.
    public static String normalizeNullable(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return normalize(value);
    }
}
