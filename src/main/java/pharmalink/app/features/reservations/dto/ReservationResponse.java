package pharmalink.app.features.reservations.dto;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
// DTO de réponse commun aux vues patient et pharmacie pour une réservation.
public class ReservationResponse {

    private Long reservationId;
    private Long pharmacyId;
    private String pharmacyName;

    // Informations patient — utiles côté pharmacie pour identifier le demandeur.
    private String patientName;
    private String patientPhone;
    private String patientEmail;

    private String status;
    private Boolean hasOrdonnance;
    private Long ordonnanceId;
    private String ordonnanceImageUrl;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime expiresAt;

    // Date de confirmation par la pharmacie — null tant que le statut n'est pas CONFIRMED.
    private LocalDateTime confirmedAt;

    // Motif de refus saisi par la pharmacie — null sauf si le statut est REFUSED.
    private String refusalReason;

    private List<ReservationStatusHistoryEntryResponse> statusHistory;
    private List<LigneReservationResponse> medications;
}