package pharmalink.app.features.reservations.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
// Represents one medication line in reservation API responses.
public class LigneReservationResponse {

    private Long   medicationId;
    private String medicationName;
    // Dénomination commune internationale — exposée pour l'affichage dans les notifications.
    private String dci;
    // Laboratoire fabricant — exposé pour l'affichage dans les notifications.
    private String laboratoire;
    private String  dosage;
    private Integer quantity;
}


