package pharmalink.app.domain.reclamations.model;

import java.text.Normalizer;
import java.util.Locale;
import pharmalink.app.common.exception.BadRequestException;

// Enumerates processing states for reclamations.
public enum StatutReclamation {
    OPEN("nouvelle", "Nouvelle", "open"),
    IN_PROGRESS("en_cours", "En cours", "in_progress", "encours"),
    RESOLVED("traitee", "Traitee", "resolved");

    private final String apiValue;
    private final String label;
    private final String[] aliases;

    StatutReclamation(String apiValue, String label, String... aliases) {
        this.apiValue = apiValue;
        this.label = label;
        this.aliases = aliases;
    }

// Returns the API status key expected by frontend clients.
    public String toApiValue() {
        return apiValue;
    }

// Parses status values from frontend keys, labels, enum names, and legacy aliases.
    public static StatutReclamation fromApiValue(String value) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException("status is required");
        }

        String normalizedInput = normalize(value);

        for (StatutReclamation status : values()) {
            if (status.matches(normalizedInput)) {
                return status;
            }
        }

        throw new BadRequestException("Unsupported reclamation status: " + value);
    }

// Checks status against known forms while staying compatible with persisted enum names.
    private boolean matches(String normalizedInput) {
        if (normalize(apiValue).equals(normalizedInput)
                || normalize(label).equals(normalizedInput)
                || normalize(name()).equals(normalizedInput)) {
            return true;
        }

        for (String alias : aliases) {
            if (normalize(alias).equals(normalizedInput)) {
                return true;
            }
        }

        return false;
    }

// Normalizes text to support case/accents/spacing-insensitive comparisons.
    private static String normalize(String value) {
        String withoutAccents = Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");

        return withoutAccents
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", " ")
                .trim()
                .replaceAll("\\s+", " ");
    }
}
