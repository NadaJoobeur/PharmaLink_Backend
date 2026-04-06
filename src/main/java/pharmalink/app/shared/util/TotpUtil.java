package pharmalink.app.shared.util;

import com.warrenstrange.googleauth.GoogleAuthenticator;
import com.warrenstrange.googleauth.GoogleAuthenticatorKey;
import com.warrenstrange.googleauth.GoogleAuthenticatorQRGenerator;
import org.springframework.stereotype.Component;

@Component
public class TotpUtil {

    private final GoogleAuthenticator googleAuthenticator;

    public TotpUtil() {
        this.googleAuthenticator = new GoogleAuthenticator();
    }

    // ── Générer un nouveau secret TOTP ────────────────────────
    // Appelé une seule fois par DataInitializer à la création du compte admin
    public String generateSecret() {
        GoogleAuthenticatorKey key = googleAuthenticator.createCredentials();
        return key.getKey();
    }

    // ── Valider le code soumis par l'admin ────────────────────
    // Appelé à chaque login étape 2
    // code = les 6 chiffres affichés dans Google Authenticator
    public boolean validateCode(String secret, int code) {
        return googleAuthenticator.authorize(secret, code);
    }

    // ── Générer l'URL du QR code ──────────────────────────────
    // Appelé une seule fois au setup pour que l'admin scanne avec son téléphone
    // issuer = nom affiché dans Google Authenticator
    // accountName = email de l'admin
    public String generateQrCodeUrl(String secret, String accountName) {
        return GoogleAuthenticatorQRGenerator.getOtpAuthTotpURL(
                "PharmaLink",   // issuer — nom affiché dans l'app
                accountName,    // email de l'admin
                new GoogleAuthenticatorKey
                        .Builder(secret)
                        .build()
        );
    }
}

