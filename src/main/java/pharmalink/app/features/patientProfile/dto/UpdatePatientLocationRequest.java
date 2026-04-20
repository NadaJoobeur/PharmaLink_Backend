package pharmalink.app.features.patientProfile.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

// Transporte la position a enregistrer pour le patient connecte.
@Getter
@Setter
public class UpdatePatientLocationRequest {

    @NotNull(message = "La latitude est obligatoire")
    private Double latitude;

    @NotNull(message = "La longitude est obligatoire")
    private Double longitude;
}
