package pharmalink.app.features.approvisionnements.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
// Payload used by pharmacy staff to process one supply request.
public class TraiterDemandeApprovisionnementRequest {

    @NotBlank(message = "nextStatut est obligatoire")
    private String nextStatut;

    @Size(max = 500, message = "notePharmacien ne peut pas depasser 500 caracteres")
    private String notePharmacien;

    @Size(max = 100, message = "delaiEstime ne peut pas depasser 100 caracteres")
    private String delaiEstime;
}