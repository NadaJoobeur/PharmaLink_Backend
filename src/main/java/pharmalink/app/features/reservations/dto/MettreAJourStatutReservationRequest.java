package pharmalink.app.features.reservations.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
// Corps de la requête PATCH pour mettre à jour le statut d'une réservation.
public class MettreAJourStatutReservationRequest {

    @NotBlank(message = "status est obligatoire")
    private String status;

    // Obligatoire uniquement lorsque status = "refused".
    // La validation conditionnelle est assurée dans le service, pas ici,
    // car @NotBlank s'appliquerait à tous les statuts ce qui est incorrect.
    private String refusalReason;
}
