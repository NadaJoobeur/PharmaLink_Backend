package pharmalink.app.features.ordonnances.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
// Represents URL-only ordonnance creation payload.
public class CreerOrdonnanceUrlRequest {

    @NotBlank(message = "imageUrl is required")
    private String imageUrl;
}


