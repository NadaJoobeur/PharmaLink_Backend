package pharmalink.app.config;

import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.MapPropertySource;

import java.util.Map;

public class DotenvConfig implements
        ApplicationContextInitializer<ConfigurableApplicationContext> {
            
    @Override
    public void initialize(ConfigurableApplicationContext context) {
        Dotenv dotenv = Dotenv.configure()
                .ignoreIfMissing()  // pas d'erreur si .env absent (prod)
                .load();
                System.out.println("DotenvConfig exécuté");

                Map<String, Object> envVars = Map.ofEntries(
                Map.entry("DB_URL", dotenv.get("DB_URL", "")),
                Map.entry("DB_USER", dotenv.get("DB_USER", "")),
                Map.entry("DB_PASS", dotenv.get("DB_PASS", "")),
                Map.entry("JWT_SECRET", dotenv.get("JWT_SECRET", "")),
                Map.entry("JWT_EXPIRATION", dotenv.get("JWT_EXPIRATION", "")),
                Map.entry("JWT_TEMP_EXPIRATION", dotenv.get("JWT_TEMP_EXPIRATION", "")),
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
                Map.entry("FRONTEND_ASSISTANT_ACTIVATION_URL", dotenv.get("FRONTEND_ASSISTANT_ACTIVATION_URL", ""))
        );


        context.getEnvironment()
               .getPropertySources()
               .addFirst(new MapPropertySource("dotenvConfig", envVars));
               System.out.println("DB_URL = " + dotenv.get("DB_URL"));
    }
}
