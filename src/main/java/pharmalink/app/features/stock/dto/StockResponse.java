package pharmalink.app.features.stock.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import pharmalink.app.domain.medicaments.model.FormeGalenique;

// Reponse API representant une vue plate d un stock pour le frontend.
public record StockResponse(
        Long stockId,
        Long pharmacieId,
        Long medicamentId,
        String nomCommercial,
        String dci,
        String dosage,
        FormeGalenique forme,
        String laboratoire,
        Integer quantite,
        BigDecimal prixVente,
        Integer seuilAlerte,
        LocalDateTime dateMaj
) {
}
