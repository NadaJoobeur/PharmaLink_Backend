package pharmalink.app.features.reservations.dto;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
// DTO de réponse commun aux vues patient, pharmacie et admin pour une réservation.
public class ReservationResponse {

    private Long   reservationId;
    private Long   pharmacyId;
    private String pharmacyName;
    private String pharmacyCity; // Ville de la pharmacie — utilisée par la vue admin.

    private String patientName;
    private String patientPhone;
    private String patientEmail;

    private String  status;
    private Boolean hasOrdonnance;
    private Long    ordonnanceId;
    private String  ordonnanceImageUrl;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime expiresAt;
    private LocalDateTime confirmedAt;

    private String refusalReason;

    private List<ReservationStatusHistoryEntryResponse> statusHistory;
    private List<LigneReservationResponse>              medications;
}