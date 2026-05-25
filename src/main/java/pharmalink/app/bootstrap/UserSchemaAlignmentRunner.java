package pharmalink.app.bootstrap;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
// Ensures recently introduced auth columns exist on legacy user tables.
public class UserSchemaAlignmentRunner implements ApplicationRunner {

    private static final String ADD_PASSWORD_CHANGE_REQUIRED_COLUMN_SQL = """
            ALTER TABLE public.utilisateurs
            ADD COLUMN IF NOT EXISTS password_change_required boolean NOT NULL DEFAULT false
            """;

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        log.info("Starting utilisateurs schema alignment checks.");
        jdbcTemplate.execute(ADD_PASSWORD_CHANGE_REQUIRED_COLUMN_SQL);
        log.info("Completed utilisateurs schema alignment checks.");
    }
}
