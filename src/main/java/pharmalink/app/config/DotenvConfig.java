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

        Map<String, Object> envVars = Map.of(
                "DB_URL",  dotenv.get("DB_URL",  ""),
                "DB_USER", dotenv.get("DB_USER", ""),
                "DB_PASS", dotenv.get("DB_PASS", ""),
                "JWT_SECRET",    dotenv.get("JWT_SECRET",     ""),
                "JWT_EXPIRATION",dotenv.get("JWT_EXPIRATION", ""),
                "JWT_TEMP_EXPIRATION", dotenv.get("JWT_TEMP_EXPIRATION",  ""),
                "ADMIN_EMAIL", dotenv.get("ADMIN_EMAIL",          ""),
                "ADMIN_PASSWORD", dotenv.get("ADMIN_PASSWORD",       ""),
                "ADMIN_NOM", dotenv.get("ADMIN_NOM",            ""),
                "ADMIN_PRENOM", dotenv.get("ADMIN_PRENOM",         "")
        );

        context.getEnvironment()
               .getPropertySources()
               .addFirst(new MapPropertySource("dotenvConfig", envVars));
               System.out.println("DB_URL = " + dotenv.get("DB_URL"));
    }
}
