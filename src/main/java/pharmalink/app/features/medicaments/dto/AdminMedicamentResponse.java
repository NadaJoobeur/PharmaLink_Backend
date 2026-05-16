package pharmalink.app.features.medicaments.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import pharmalink.app.domain.medicaments.model.FormeMedicament;

// Vue plate d un medicament en stock pour l admin.
public record AdminMedicamentResponse(
        Long stockId,
        Long pharmacieId,
        String pharmacieNom,
        String pharmacieVille,
        Long medicamentId,
        String nomCommercial,
        String dci,
        String dosage,
        String dosageUnit,
        FormeMedicament forme,
        String laboratoire,
        Integer quantite,
        BigDecimal prixVente,
        Integer seuilAlerte,
        AdminMedicamentStockStatus statutStock,
        LocalDateTime dateMaj
) {
}
