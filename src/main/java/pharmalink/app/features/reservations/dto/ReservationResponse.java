package pharmalink.app.features.reservations.dto;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
// Represents reservation data returned to patient clients.
public class ReservationResponse {

    private Long reservationId;
    private Long pharmacyId;
    private String pharmacyName;
    private String status;
    private Boolean hasOrdonnance;
    private Long ordonnanceId;
    private String ordonnanceImageUrl;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime expiresAt;
    private List<ReservationStatusHistoryEntryResponse> statusHistory;
    private List<LigneReservationResponse> medications;
}


