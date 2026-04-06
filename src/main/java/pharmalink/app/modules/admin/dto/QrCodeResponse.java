package pharmalink.app.modules.admin.dto;

import lombok.Builder;
import lombok.Getter;

@Getter @Builder
public class QrCodeResponse {
    // URL otpauth standard utilisée par Google Authenticator
    private String otpauthUrl;

    // Secret affiché aussi en fallback manuel
    private String totpSecret;
}
