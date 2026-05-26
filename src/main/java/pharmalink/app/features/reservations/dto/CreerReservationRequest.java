package pharmalink.app.features.reservations.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
// Represents reservation creation request body.
public class CreerReservationRequest {

    @NotBlank(message = "pharmacyId is required")
    private String pharmacyId;

    @Valid
    @NotEmpty(message = "medications must contain at least one item")
    @JsonAlias("medicaments")
    @JsonProperty("medications")
    private List<CreerReservationMedicamentRequest> medicaments;

    private Boolean hasOrdonnance;

    private String ordonnanceId;

    private String ordonnanceImageUrl;
}