package pharmalink.app.features.reservations.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
// Represents one medication line in reservation API responses.
public class LigneReservationResponse {

    private Long medicationId;
    private String medicationName;
    private String dosage;
    private Integer quantity;
}


