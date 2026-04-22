package pharmalink.app.domain.reclamations.model;

import pharmalink.app.common.exception.BadRequestException;

// Enumerates sender roles accepted by reclamation APIs.
public enum RoleSourceReclamation {
    PATIENT("patient"),
    PHARMACIEN("pharmacien"),
    ASSISTANT("assistant");

    private final String apiValue;

    RoleSourceReclamation(String apiValue) {
        this.apiValue = apiValue;
    }

// Returns the API value used for JSON payloads.
    public String toApiValue() {
        return apiValue;
    }

// Parses the API string value into a source role enum.
    public static RoleSourceReclamation fromApiValue(String value) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException("sourceRole is required");
        }

        for (RoleSourceReclamation role : values()) {
            if (role.apiValue.equalsIgnoreCase(value.trim())) {
                return role;
            }
        }

        throw new BadRequestException("Unsupported sourceRole: " + value);
    }
}


