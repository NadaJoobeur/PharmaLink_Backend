package pharmalink.app.features.reservations.mapper;

import java.util.List;
import java.util.ArrayList;
import org.springframework.stereotype.Component;
import pharmalink.app.domain.reservations.model.Reservation;
import pharmalink.app.domain.reservations.model.StatutReservation;
import pharmalink.app.features.reservations.dto.LigneReservationResponse;
import pharmalink.app.features.reservations.dto.ReservationResponse;
import pharmalink.app.features.reservations.dto.ReservationStatusHistoryEntryResponse;

@Component
// Maps reservation entities into API response DTOs.
public class ReservationMapper {

// Converts one reservation entity into frontend response structure.
    public ReservationResponse toResponse(Reservation reservation) {
        List<LigneReservationResponse> items = reservation.getItems().stream()
                .map(item -> LigneReservationResponse.builder()
                        .medicationId(item.getMedicament().getId())
                        .medicationName(item.getMedicament().getNomCommercial())
                        .quantity(item.getQuantity())
                        .build())
                .toList();

        List<ReservationStatusHistoryEntryResponse> history = buildStatusHistory(reservation);

        return ReservationResponse.builder()
                .reservationId(reservation.getId())
                .pharmacyId(reservation.getPharmacie().getId())
                .pharmacyName(reservation.getPharmacie().getNom())
                .status(reservation.getStatus().toApiValue())
                .hasOrdonnance(reservation.getHasOrdonnance())
                .ordonnanceId(reservation.getOrdonnance() == null ? null : reservation.getOrdonnance().getId())
                .ordonnanceImageUrl(reservation.getOrdonnance() == null ? null : reservation.getOrdonnance().getImageUrl())
                .createdAt(reservation.getCreatedAt())
                                .updatedAt(reservation.getUpdatedAt())
                .expiresAt(reservation.getExpiresAt())
                                .statusHistory(history)
                .medications(items)
                .build();
    }

// Creates a lightweight timeline based on reservation lifecycle timestamps.
        private List<ReservationStatusHistoryEntryResponse> buildStatusHistory(Reservation reservation) {
                List<ReservationStatusHistoryEntryResponse> history = new ArrayList<>();

                history.add(ReservationStatusHistoryEntryResponse.builder()
                                .status(StatutReservation.PENDING.toApiValue())
                                .date(reservation.getCreatedAt())
                                .note("réservation créée")
                                .build());

                if (reservation.getStatus() != StatutReservation.PENDING && reservation.getUpdatedAt() != null) {
                        String statusNote = reservation.getStatus() == StatutReservation.CANCELLED
                                        ? "réservation annulée"
                                        : "statut de réservation mis à jour";

                        history.add(ReservationStatusHistoryEntryResponse.builder()
                                        .status(reservation.getStatus().toApiValue())
                                        .date(reservation.getUpdatedAt())
                                        .note(statusNote)
                                        .build());
                }

                return history;
        }
}


