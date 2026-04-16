package pharmalink.app.features.reservations.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
// Represents reservation status update payload.
public class MettreAJourStatutReservationRequest {

    @NotBlank(message = "status is required")
    private String status;
}


