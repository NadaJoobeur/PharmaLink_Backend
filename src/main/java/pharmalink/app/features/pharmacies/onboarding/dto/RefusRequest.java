package pharmalink.app.features.pharmacies.onboarding.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
// Transporte le motif de refus saisi par l'administrateur.
public class RefusRequest {

    @NotBlank(message = "Le motif de refus est obligatoire")
    @Size(max = 500, message = "Le motif de refus ne doit pas dÃ©passer 500 caractÃ¨res")
    private String motif;
}
