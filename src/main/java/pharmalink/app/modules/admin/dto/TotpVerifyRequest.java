package pharmalink.app.modules.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TotpVerifyRequest {

    @NotBlank(message = "Le token temporaire est obligatoire")
    private String tempToken;

    @NotNull(message = "Le code TOTP est obligatoire")
    @Min(value = 100000, message = "Le code TOTP doit avoir 6 chiffres")
    @Max(value = 999999, message = "Le code TOTP doit avoir 6 chiffres")
    private Integer totpCode;
}
