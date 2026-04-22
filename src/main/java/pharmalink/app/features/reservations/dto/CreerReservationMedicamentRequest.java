package pharmalink.app.features.reservations.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
// Represents one reservation line in creation payload.
public class CreerReservationMedicamentRequest {

    @NotBlank(message = "medications[].medicationId is required")
    @JsonAlias("medicamentId")
    @JsonProperty("medicationId")
    private String medicamentId;

    @NotNull(message = "medications[].quantity is required")
    @Min(value = 1, message = "medications[].quantity must be >= 1")
    private Integer quantity;
}


