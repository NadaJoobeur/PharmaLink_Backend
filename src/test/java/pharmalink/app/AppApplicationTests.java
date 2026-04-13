package pharmalink.app;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ContextConfiguration;
import pharmalink.app.config.DotenvConfig;

@SpringBootTest
@ContextConfiguration(initializers = DotenvConfig.class)
class AppApplicationTests {

	@Test
	void contextLoads() {
	}

}
