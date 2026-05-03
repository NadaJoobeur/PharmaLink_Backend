package pharmalink.app.features.medicaments.service;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

// Cette classe normalise les textes de recherche medicament pour les comparaisons deterministes.
public final class MedicationSearchTextNormalizer {

    private MedicationSearchTextNormalizer() {
    }

    // Cette methode normalise accents, casse et ponctuation pour les comparaisons.
    public static String normalize(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }

        return Normalizer.normalize(value.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replace('µ', 'u')
                .replaceAll("[^a-z0-9]+", " ")
                .trim()
                .replaceAll("\\s+", " ");
    }

    // Cette methode supprime les espaces pour comparer les variantes collees.
    public static String compact(String value) {
        return normalize(value).replace(" ", "");
    }

    // Cette methode decoupe le texte normalise en tokens comparables.
    public static List<String> tokens(String value) {
        String normalized = normalize(value);

        if (normalized.isEmpty()) {
            return List.of();
        }

        return Arrays.stream(normalized.split(" "))
                .filter(token -> !token.isBlank())
                .toList();
    }
}
