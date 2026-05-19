package pharmalink.app.domain.reservations.model;

import java.util.EnumSet;
import java.util.Map;
import pharmalink.app.common.exception.BadRequestException;

// Énumère les statuts d'une réservation et les transitions autorisées par rôle.
public enum StatutReservation {

    PENDING("pending"),
    CONFIRMED("confirmed"),
    REFUSED("refused"),
    CANCELLED("cancelled"),
    EXPIRED("expired"),
    RETRIEVED("retrieved");

    private final String apiValue;

    // -------------------------------------------------------------------------
    // Matrice des transitions autorisées par rôle
    // -------------------------------------------------------------------------

    /**
     * Transitions autorisées pour le personnel pharmacie (pharmacien ou assistant).
     * Toute combinaison absente de cette map est interdite.
     *
     *   PENDING   → CONFIRMED, REFUSED
     *   CONFIRMED → RETRIEVED, EXPIRED
     *   Les statuts terminaux (REFUSED, CANCELLED, EXPIRED, RETRIEVED) ne peuvent plus évoluer.
     */
    private static final Map<StatutReservation, EnumSet<StatutReservation>> TRANSITIONS_STAFF = Map.of(
            PENDING,   EnumSet.of(CONFIRMED, REFUSED),
            CONFIRMED, EnumSet.of(RETRIEVED, EXPIRED)
    );

    /**
     * Transitions autorisées pour le patient.
     * Le patient ne peut qu'annuler, et uniquement depuis PENDING ou CONFIRMED.
     *
     *   PENDING   → CANCELLED
     *   CONFIRMED → CANCELLED
     */
    private static final Map<StatutReservation, EnumSet<StatutReservation>> TRANSITIONS_PATIENT = Map.of(
            PENDING,   EnumSet.of(CANCELLED),
            CONFIRMED, EnumSet.of(CANCELLED)
    );

    // -------------------------------------------------------------------------
    // Constructeur
    // -------------------------------------------------------------------------

    StatutReservation(String apiValue) {
        this.apiValue = apiValue;
    }

    // -------------------------------------------------------------------------
    // API de conversion
    // -------------------------------------------------------------------------

    // Retourne la valeur chaîne attendue par les clients API.
    public String toApiValue() {
        return apiValue;
    }

    // Convertit une chaîne API en constante d'enum — lève BadRequestException si inconnue.
    public static StatutReservation fromApiValue(String value) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException("status est obligatoire.");
        }
        for (StatutReservation statut : values()) {
            if (statut.apiValue.equalsIgnoreCase(value.trim())) {
                return statut;
            }
        }
        throw new BadRequestException("Statut de réservation non reconnu : '" + value + "'.");
    }

    // -------------------------------------------------------------------------
    // Vérification des transitions
    // -------------------------------------------------------------------------

    /**
     * Vérifie si la transition depuis ce statut vers {@code cible} est autorisée
     * pour le personnel pharmacie.
     * Retourne false si le statut courant est terminal (absent de la map).
     */
    public boolean peutTransitionnerVersStaff(StatutReservation cible) {
        EnumSet<StatutReservation> autorisees = TRANSITIONS_STAFF.get(this);
        return autorisees != null && autorisees.contains(cible);
    }

    /**
     * Vérifie si la transition depuis ce statut vers {@code cible} est autorisée
     * pour le patient.
     * Retourne false si le statut courant est terminal (absent de la map).
     */
    public boolean peutTransitionnerVersPatient(StatutReservation cible) {
        EnumSet<StatutReservation> autorisees = TRANSITIONS_PATIENT.get(this);
        return autorisees != null && autorisees.contains(cible);
    }

    // L admin peut corriger librement un statut vers n importe quel autre statut.
    public boolean peutTransitionnerVersAdmin(StatutReservation cible) {
        return cible != null && cible != this;
    }
}
