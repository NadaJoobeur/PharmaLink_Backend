package pharmalink.app.features.auth.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@ConfigurationProperties(prefix = "app.auth")
@Validated
@Getter
@Setter
// Regroupe les parametres de configuration propres aux flux d'authentification.
public class AuthProperties {

    @NotBlank
    private String frontendVerifyUrl = "http://localhost:8080/api/auth/verify-email";

    @NotBlank
    private String frontendResetPasswordUrl = "http://localhost:4200/auth/reset-password";

    @NotBlank
    private String frontendVerifySuccessUrl = "http://localhost:4200/auth/verify-success";

    @NotBlank
    private String frontendVerifyErrorUrl = "http://localhost:4200/auth/verify-error";

    @NotBlank
    private String mailFrom = "no-reply@pharmalink.local";

    @Min(1)
    private long emailVerificationExpirationMinutes = 1440;

    @Min(1)
    private long passwordResetExpirationMinutes = 30;
}
