package pharmalink.app.features.pharmacies.onboarding.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
// Transporte le token et le mot de passe choisis lors de l'activation du pharmacien.
public class PharmacienActivationRequest {

    @NotBlank(message = "Le token d'activation est obligatoire")
    private String token;

    @NotBlank(message = "Le mot de passe est obligatoire")
    @Size(min = 8, message = "Le mot de passe doit contenir au moins 8 caractÃ¨res")
    private String password;
}
