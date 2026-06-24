package pharmalink.app.features.approvisionnements.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
// Request payload used when a patient creates a supply request.
public class CreerDemandeApprovisionnementRequest {

    @NotNull(message = "pharmacieId est obligatoire")
    private Long pharmacieId;

    private Long medicamentId;

    @Size(max = 255, message = "nomMedicamentLibre ne peut pas depasser 255 caracteres")
    private String nomMedicamentLibre;

    @Size(max = 100, message = "formePharmaceutique ne peut pas depasser 100 caracteres")
    private String formePharmaceutique;

    @Size(max = 100, message = "dose ne peut pas depasser 100 caracteres")
    private String dose;

    @Size(max = 50, message = "unite ne peut pas depasser 50 caracteres")
    private String unite;

    @Size(max = 50, message = "ordonnanceId ne peut pas depasser 50 caracteres")
    private String ordonnanceId;

    @Size(max = 500, message = "message ne peut pas depasser 500 caracteres")
    private String message;
}