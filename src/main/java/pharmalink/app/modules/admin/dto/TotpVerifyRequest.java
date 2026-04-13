package pharmalink.app.modules.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TotpVerifyRequest {

    @NotBlank(message = "Le token temporaire est obligatoire")
    private String tempToken;

    @NotBlank(message = "Le code TOTP est obligatoire")
    @Pattern(regexp = "^\\d{6}$", message = "Le code TOTP doit avoir 6 chiffres")
    private String totpCode;
}
