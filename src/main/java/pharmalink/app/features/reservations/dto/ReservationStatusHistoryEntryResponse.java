package pharmalink.app.features.reservations.dto;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
// Represents one status timeline entry for a reservation.
public class ReservationStatusHistoryEntryResponse {

    private String status;
    private LocalDateTime date;
    private String note;
}
