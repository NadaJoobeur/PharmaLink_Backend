package pharmalink.app.features.pharmacies.onboarding.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
// Retourne le resultat d'activation d'un compte pharmacien ou assistant.
public class PharmacienActivationResponse {

    private String message;
    private String email;
}
