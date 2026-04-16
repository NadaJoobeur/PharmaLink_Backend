package pharmalink.app.domain.reclamations.model;

import pharmalink.app.common.exception.BadRequestException;

// Enumerates predefined claim types expected by the frontend.
public enum TypeReclamation {
    RESERVATION_SUIVI("reservation_suivi"),
    MEDICAMENT_INDISPONIBLE("medicament_indisponible"),
    ORDONNANCE_VERIFICATION("ordonnance_verification"),
    RETARD_RETRAIT("retard_retrait"),
    FACTURATION("facturation"),
    COMPTE_PATIENT("compte_patient"),
    AUTRE("autre");

    private final String apiValue;

    TypeReclamation(String apiValue) {
        this.apiValue = apiValue;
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

        for (TypeReclamation type : values()) {
            if (type.apiValue.equalsIgnoreCase(value.trim())) {
                return type;
            }
        }

        throw new BadRequestException("Unsupported claimType: " + value);
    }
}


