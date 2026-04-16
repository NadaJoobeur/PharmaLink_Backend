package pharmalink.app.features.reservations.mapper;

import java.util.List;
import org.springframework.stereotype.Component;
import pharmalink.app.domain.reservations.model.Reservation;
import pharmalink.app.features.reservations.dto.LigneReservationResponse;
import pharmalink.app.features.reservations.dto.ReservationResponse;

@Component
// Maps reservation entities into API response DTOs.
public class ReservationMapper {

// Converts one reservation entity into frontend response structure.
    public ReservationResponse toResponse(Reservation reservation) {
        List<LigneReservationResponse> items = reservation.getItems().stream()
                .map(item -> LigneReservationResponse.builder()
                        .medicationId(item.getMedicament().getId())
                        .medicationName(item.getMedicament().getName())
                        .quantity(item.getQuantity())
                        .build())
                .toList();

        return ReservationResponse.builder()
                .reservationId(reservation.getId())
                .pharmacyId(reservation.getPharmacie().getId())
                .pharmacyName(reservation.getPharmacie().getNom())
                .status(reservation.getStatus().toApiValue())
                .hasOrdonnance(reservation.getHasOrdonnance())
                .ordonnanceId(reservation.getOrdonnance() == null ? null : reservation.getOrdonnance().getId())
                .ordonnanceImageUrl(reservation.getOrdonnance() == null ? null : reservation.getOrdonnance().getImageUrl())
                .createdAt(reservation.getCreatedAt())
                .expiresAt(reservation.getExpiresAt())
                .medications(items)
                .build();
    }
}


