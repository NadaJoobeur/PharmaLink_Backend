package pharmalink.app.domain.reservations.model;

import pharmalink.app.common.exception.BadRequestException;

// Enumerates reservation states exchanged with the frontend.
public enum StatutReservation {
    PENDING("pending"),
    CONFIRMED("confirmed"),
    REFUSED("refused"),
    CANCELLED("cancelled"),
    EXPIRED("expired"),
    RETRIEVED("retrieved");

    private final String apiValue;

    StatutReservation(String apiValue) {
        this.apiValue = apiValue;
    }

// Returns the string value expected by API clients.
    public String toApiValue() {
        return apiValue;
    }

// Parses an API status string to the corresponding enum.
    public static StatutReservation fromApiValue(String value) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException("status is required");
        }

        for (StatutReservation status : values()) {
            if (status.apiValue.equalsIgnoreCase(value.trim())) {
                return status;
            }
        }

        throw new BadRequestException("Unsupported reservation status: " + value);
    }
}


