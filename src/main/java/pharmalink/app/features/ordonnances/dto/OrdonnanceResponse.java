package pharmalink.app.features.ordonnances.dto;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
// Represents ordonnance payload returned to the frontend.
public class OrdonnanceResponse {

    private Long id;
    private Long reservationId;
    private String imageUrl;
    private String status;
    private String extractedText;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<MedicamentExtraitResponse> medications;
}


