package pharmalink.app.features.reclamations.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
// Represents admin payload used to answer and update a reclamation.
public class TraiterReclamationRequest {

    @NotBlank(message = "response is required")
    @Size(min = 5, max = 2000, message = "response length must be between 5 and 2000")
    private String response;

    @NotBlank(message = "nextStatus is required")
    private String nextStatus;
}
