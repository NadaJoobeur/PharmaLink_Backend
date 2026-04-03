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
                "JWT_EXPIRATION",dotenv.get("JWT_EXPIRATION", "")
        );

        context.getEnvironment()
               .getPropertySources()
               .addFirst(new MapPropertySource("dotenvConfig", envVars));
               System.out.println("DB_URL = " + dotenv.get("DB_URL"));
    }
}
