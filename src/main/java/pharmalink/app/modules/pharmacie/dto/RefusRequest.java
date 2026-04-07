package pharmalink.app.modules.pharmacie.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RefusRequest {

    @NotBlank(message = "Le motif de refus est obligatoire")
    @Size(max = 500, message = "Le motif de refus ne doit pas dépasser 500 caractères")
    private String motif;
}
