package pharmalink.app.config;

import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.MapPropertySource;

import java.util.Map;

// Charge les variables du fichier .env dans l'environnement Spring.
public class DotenvConfig implements
        ApplicationContextInitializer<ConfigurableApplicationContext> {

    @Override
    // Injecte les variables utiles au projet avant le demarrage du contexte.
    public void initialize(ConfigurableApplicationContext context) {
        Dotenv dotenv = Dotenv.configure()
                .ignoreIfMissing()
                .load();
        System.out.println("DotenvConfig execute");

        Map<String, Object> envVars = Map.ofEntries(
                Map.entry("DB_URL", dotenv.get("DB_URL", "")),
                Map.entry("DB_USER", dotenv.get("DB_USER", "")),
                Map.entry("DB_PASS", dotenv.get("DB_PASS", "")),
                Map.entry("JWT_SECRET", dotenv.get("JWT_SECRET", "")),
                Map.entry("JWT_EXPIRATION", dotenv.get("JWT_EXPIRATION", "")),
                Map.entry("JWT_TEMP_EXPIRATION", dotenv.get("JWT_TEMP_EXPIRATION", "")),
                Map.entry("JWT_REMEMBER_EXPIRATION", dotenv.get("JWT_REMEMBER_EXPIRATION", "2592000000")),
                Map.entry("ADMIN_EMAIL", dotenv.get("ADMIN_EMAIL", "")),
                Map.entry("ADMIN_PASSWORD", dotenv.get("ADMIN_PASSWORD", "")),
                Map.entry("ADMIN_NOM", dotenv.get("ADMIN_NOM", "")),
                Map.entry("ADMIN_PRENOM", dotenv.get("ADMIN_PRENOM", "")),
                Map.entry("JWT_ACTIVATION_EXPIRATION", dotenv.get("JWT_ACTIVATION_EXPIRATION", "")),
                Map.entry("MAIL_HOST", dotenv.get("MAIL_HOST", "")),
                Map.entry("MAIL_PORT", dotenv.get("MAIL_PORT", "")),
                Map.entry("MAIL_USERNAME", dotenv.get("MAIL_USERNAME", "")),
                Map.entry("MAIL_PASSWORD", dotenv.get("MAIL_PASSWORD", "")),
                Map.entry("MAIL_SMTP_AUTH", dotenv.get("MAIL_SMTP_AUTH", "false")),
                Map.entry("MAIL_SMTP_STARTTLS_ENABLE", dotenv.get("MAIL_SMTP_STARTTLS_ENABLE", "false")),
                Map.entry("FRONTEND_ACTIVATION_URL", dotenv.get("FRONTEND_ACTIVATION_URL", "")),
                Map.entry("FRONTEND_ASSISTANT_ACTIVATION_URL", dotenv.get("FRONTEND_ASSISTANT_ACTIVATION_URL", "")),
                Map.entry("APP_DEMO_SEED_ENABLED", dotenv.get("APP_DEMO_SEED_ENABLED", "false")),
                Map.entry("APP_FRONTEND_VERIFY_URL", dotenv.get(
                        "APP_FRONTEND_VERIFY_URL",
                        "http://localhost:8080/api/auth/verify-email"
                )),
                Map.entry("APP_FRONTEND_RESET_PASSWORD_URL", dotenv.get(
                        "APP_FRONTEND_RESET_PASSWORD_URL",
                        "http://localhost:4200/auth/reset-password"
                )),
                Map.entry("APP_MAIL_FROM", dotenv.get("APP_MAIL_FROM", "no-reply@pharmalink.local")),
                Map.entry("APP_EMAIL_VERIFICATION_EXPIRATION_MINUTES", dotenv.get(
                        "APP_EMAIL_VERIFICATION_EXPIRATION_MINUTES",
                        "1440"
                )),
                Map.entry("APP_PASSWORD_RESET_EXPIRATION_MINUTES", dotenv.get(
                        "APP_PASSWORD_RESET_EXPIRATION_MINUTES",
                        "30"
                )),
                Map.entry("APP_RESERVATIONS_EXPIRATION_FIXED_DELAY_MS", dotenv.get(
                        "APP_RESERVATIONS_EXPIRATION_FIXED_DELAY_MS",
                        "60000"
                )),
                Map.entry("APP_PUSH_ENABLED", dotenv.get("APP_PUSH_ENABLED", "false")),
                Map.entry("APP_PUSH_VAPID_PUBLIC_KEY", dotenv.get("APP_PUSH_VAPID_PUBLIC_KEY", "")),
                Map.entry("APP_PUSH_VAPID_PRIVATE_KEY", dotenv.get("APP_PUSH_VAPID_PRIVATE_KEY", "")),
                Map.entry("OCR_SERVICE_URL", dotenv.get("OCR_SERVICE_URL", "http://localhost:5000")),
                Map.entry("APP_PUSH_VAPID_SUBJECT", dotenv.get(
                        "APP_PUSH_VAPID_SUBJECT",
                        "mailto:no-reply@pharmalink.local"
                ))
        );

        context.getEnvironment()
                .getPropertySources()
                .addFirst(new MapPropertySource("dotenvConfig", envVars));
        System.out.println("DB_URL = " + dotenv.get("DB_URL"));
    }
}
