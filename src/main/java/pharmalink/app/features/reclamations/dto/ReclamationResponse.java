package pharmalink.app.features.reclamations.dto;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
// Represents reclamation payload returned by API endpoints.
public class ReclamationResponse {

    private Long id;
    private Long senderUserId;
    private String sourceRole;
    private String senderName;
    private String senderEmail;
    private String pharmacyName;
    private String claimType;
    private String customClaimType;
    private String message;
    private String status;
    private String response;
    private LocalDateTime respondedAt;
    private LocalDateTime createdAt;
}
