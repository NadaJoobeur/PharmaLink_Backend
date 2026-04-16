package pharmalink.app.features.reclamations.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
// Represents reclamation creation payload.
public class CreerReclamationRequest {

    @NotBlank(message = "sourceRole is required")
    private String sourceRole;

    @NotBlank(message = "senderName is required")
    private String senderName;

    @NotBlank(message = "senderEmail is required")
    @Email(message = "senderEmail must be valid")
    private String senderEmail;

    @NotBlank(message = "pharmacyName is required")
    private String pharmacyName;

    @NotBlank(message = "claimType is required")
    private String claimType;

    @Size(min = 3, max = 120, message = "customClaimType length must be between 3 and 120")
    private String customClaimType;

    @NotBlank(message = "message is required")
    @Size(min = 20, max = 1000, message = "message length must be between 20 and 1000")
    private String message;
}


