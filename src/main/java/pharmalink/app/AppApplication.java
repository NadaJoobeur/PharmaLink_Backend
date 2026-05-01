package pharmalink.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import pharmalink.app.config.DotenvConfig;

@SpringBootApplication
@EnableAsync
@EnableScheduling
// Point d entree principal qui demarre l application Spring Boot.
public class AppApplication {

    // Lance l application avec l initialisation des variables d environnement.
    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(AppApplication.class);
        app.addInitializers(new DotenvConfig());
        app.run(args);
    }
}
