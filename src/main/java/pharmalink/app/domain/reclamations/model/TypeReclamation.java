package pharmalink.app.domain.reclamations.model;

import java.text.Normalizer;
import java.util.Locale;
import pharmalink.app.common.exception.BadRequestException;

// Enumerates predefined claim types expected by the frontend.
public enum TypeReclamation {
    RESERVATION_SUIVI(
        "reservation_suivi",
        "Réservation non mise à jour",
        "Reservation non mise a jour"
    ),
    MEDICAMENT_INDISPONIBLE(
        "medicament_indisponible",
        "Médicament non trouvé ou manquant",
        "Medicament non trouve ou manquant"
    ),
    ORDONNANCE_VERIFICATION(
        "ordonnance_verification",
        "Problème de vérification d’ordonnance",
        "Probleme de verification d ordonnance"
    ),
    RETARD_RETRAIT(
        "retard_retrait",
        "Retard de traitement ou de retrait"
    ),
    FACTURATION(
        "facturation",
        "Erreur de facturation ou de prix"
    ),
    COMPTE_PATIENT(
        "compte_patient",
        "Blocage de compte ou de profil patient"
    ),
    STOCK_SYNC(
        "stock_sync",
        "Incohérence de stock synchronisé",
        "Incoherence de stock synchronise"
    ),
    RESERVATION_QUEUE(
        "reservation_queue",
        "Problème de flux des réservations",
        "Probleme de flux des reservations"
    ),
    ASSISTANT_ACCESS(
        "assistant_access",
        "Accès assistant bloqué ou limité",
        "Acces assistant bloque ou limite"
    ),
    NOTIFICATION_BUG(
        "notification_bug",
        "Notifications incorrectes ou dupliquées",
        "Notifications incorrectes ou dupliquees"
    ),
    CATALOGUE_UPDATE(
        "catalogue_update",
        "Mise à jour du catalogue impossible",
        "Mise a jour catalogue impossible"
    ),
    COMPTE_PHARMACIE(
        "compte_pharmacie",
        "Paramètres du compte pharmacie indisponibles",
        "Parametres compte pharmacie indisponibles"
    ),
    AUTRE(
        "autre",
        "Autre"
    );

    private final String apiValue;
    private final String label;
    private final String[] legacyValues;

    TypeReclamation(String apiValue, String label, String... legacyValues) {
        this.apiValue = apiValue;
    this.label = label;
    this.legacyValues = legacyValues;
    }

// Returns the claim type value used by API clients.
    public String toApiValue() {
        return apiValue;
    }

// Parses a claim type API value.
    public static TypeReclamation fromApiValue(String value) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException("claimType is required");
        }

        String normalizedInput = normalize(value);

        for (TypeReclamation type : values()) {
            if (type.matches(normalizedInput)) {
                return type;
            }
        }

        throw new BadRequestException("Unsupported claimType: " + value);
    }

// Checks if the provided input matches this type via API value, enum name, label, or legacy aliases.
    private boolean matches(String normalizedInput) {
        if (normalize(apiValue).equals(normalizedInput)
                || normalize(name()).equals(normalizedInput)
                || normalize(label).equals(normalizedInput)) {
            return true;
        }

        for (String legacyValue : legacyValues) {
            if (normalize(legacyValue).equals(normalizedInput)) {
                return true;
            }
        }

        return false;
    }

// Normalizes user-provided values to compare labels with/without accents, punctuation, and casing.
    private static String normalize(String value) {
        String withoutAccents = Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");

        return withoutAccents
                .replace('’', '\'')
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", " ")
                .trim()
                .replaceAll("\\s+", " ");
    }
}


