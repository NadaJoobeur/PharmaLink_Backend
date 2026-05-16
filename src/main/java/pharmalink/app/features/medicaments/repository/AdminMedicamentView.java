package pharmalink.app.features.medicaments.repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import pharmalink.app.domain.medicaments.model.FormeMedicament;

// Projection de lecture utilisee par la requete admin.
public record AdminMedicamentView(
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
        LocalDateTime dateMaj
) {
}
