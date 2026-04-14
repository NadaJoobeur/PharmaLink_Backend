package pharmalink.app.shared.totp;

import com.warrenstrange.googleauth.GoogleAuthenticator;
import com.warrenstrange.googleauth.GoogleAuthenticatorKey;
import com.warrenstrange.googleauth.GoogleAuthenticatorQRGenerator;
import org.springframework.stereotype.Component;

@Component
// Centralise la generation et la verification des secrets et codes TOTP.
public class TotpUtil {

    private final GoogleAuthenticator googleAuthenticator;

// Initialise le composant Google Authenticator utilise par l'application.
    public TotpUtil() {
        this.googleAuthenticator = new GoogleAuthenticator();
    }

    // â”€â”€ GÃ©nÃ©rer un nouveau secret TOTP â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    // AppelÃ© une seule fois par DataInitializer Ã  la crÃ©ation du compte admin
    public String generateSecret() {
        GoogleAuthenticatorKey key = googleAuthenticator.createCredentials();
        return key.getKey();
    }

    // â”€â”€ Valider le code soumis par l'admin â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    // AppelÃ© Ã  chaque login Ã©tape 2
    // code = les 6 chiffres affichÃ©s dans Google Authenticator
    public boolean validateCode(String secret, int code) {
        return googleAuthenticator.authorize(secret, code);
    }

    // â”€â”€ GÃ©nÃ©rer l'URL du QR code â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    // AppelÃ© une seule fois au setup pour que l'admin scanne avec son tÃ©lÃ©phone
    // issuer = nom affichÃ© dans Google Authenticator
    // accountName = email de l'admin
    public String generateQrCodeUrl(String secret, String accountName) {
        return GoogleAuthenticatorQRGenerator.getOtpAuthTotpURL(
                "PharmaLink",   // issuer â€” nom affichÃ© dans l'app
                accountName,    // email de l'admin
                new GoogleAuthenticatorKey
                        .Builder(secret)
                        .build()
        );
    }
}

