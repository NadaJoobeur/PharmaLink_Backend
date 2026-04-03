package pharmalink.app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import pharmalink.app.config.DotenvConfig;

@SpringBootApplication
public class AppApplication {

	public static void main(String[] args) {
		SpringApplication app = new SpringApplication(AppApplication.class);
		app.addInitializers(new DotenvConfig());
		app.run(args);
	}

}
