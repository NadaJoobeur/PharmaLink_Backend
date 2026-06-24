package pharmalink.app.bootstrap;

import java.util.List;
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
@Order(Ordered.HIGHEST_PRECEDENCE + 2)
// Aligns legacy patient notification check constraints with current enum values.
public class NotificationPatientSchemaAlignmentRunner implements ApplicationRunner {

    private static final String CONSTRAINT_NAME = "notifications_patients_type_check";
    private static final String EXPECTED_TYPE_CHECK =
            "CHECK (((type)::text = ANY ((ARRAY['INFO'::character varying, 'RESERVATION'::character varying, 'ALERT'::character varying, 'APPROVISIONNEMENT'::character varying])::text[])))";

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        log.info("Starting notifications_patients schema alignment checks.");

        String currentDefinition = findTypeConstraintDefinition();
        if (currentDefinition != null && currentDefinition.contains("APPROVISIONNEMENT")) {
            log.info("notifications_patients type constraint already accepts APPROVISIONNEMENT.");
            return;
        }

        jdbcTemplate.execute("ALTER TABLE public.notifications_patients DROP CONSTRAINT IF EXISTS " + CONSTRAINT_NAME);
        jdbcTemplate.execute(
                "ALTER TABLE public.notifications_patients "
                        + "ADD CONSTRAINT " + CONSTRAINT_NAME + ' ' + EXPECTED_TYPE_CHECK
        );

        log.info("notifications_patients type constraint aligned successfully.");
    }

    private String findTypeConstraintDefinition() {
        List<String> definitions = jdbcTemplate.query(
                """
                SELECT pg_get_constraintdef(c.oid)
                FROM pg_constraint c
                JOIN pg_class t ON c.conrelid = t.oid
                JOIN pg_namespace n ON t.relnamespace = n.oid
                WHERE n.nspname = 'public'
                  AND t.relname = 'notifications_patients'
                  AND c.conname = ?
                """,
                (rs, rowNum) -> rs.getString(1),
                CONSTRAINT_NAME
        );

        return definitions.isEmpty() ? null : definitions.get(0);
    }
}