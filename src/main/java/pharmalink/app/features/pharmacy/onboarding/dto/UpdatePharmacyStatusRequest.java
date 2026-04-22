package pharmalink.app.features.pharmacy.onboarding.dto;

import jakarta.validation.constraints.NotNull;
import pharmalink.app.domain.pharmacies.model.StatutPharmacie;

// Transporte le nouveau statut admin d une pharmacie existante.
public record UpdatePharmacyStatusRequest(

        @NotNull(message = "Le statut est obligatoire")
        StatutPharmacie statut
) {
}
