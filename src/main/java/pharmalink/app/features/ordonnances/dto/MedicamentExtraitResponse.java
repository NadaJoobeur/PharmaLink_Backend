package pharmalink.app.features.ordonnances.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
// Represents one extracted medication returned by ordonnance endpoints.
public class MedicamentExtraitResponse {

    private Long id;
    private Long medicationId;
    private String detectedName;
    private String detectedDosage;
    private Double confidence;
}


