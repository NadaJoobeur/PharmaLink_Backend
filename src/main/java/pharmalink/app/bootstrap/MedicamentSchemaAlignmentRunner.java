package pharmalink.app.bootstrap;

import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@Order(Ordered.HIGHEST_PRECEDENCE)
// Aligns legacy medicaments schema types before feature runners execute.
public class MedicamentSchemaAlignmentRunner implements ApplicationRunner {

    private static final String SCHEMA_NAME = "public";
    private static final String TABLE_NAME = "medicaments";
    private static final Set<String> TEXT_COLUMNS = Set.of("name", "dci", "dosage_amount", "dosage_unit");

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        log.info("Starting medicaments schema alignment checks.");
        for (String columnName : TEXT_COLUMNS) {
            alignTextColumnIfNeeded(columnName);
        }
        log.info("Completed medicaments schema alignment checks.");
    }

// Converts one medicaments column from bytea to text when a legacy schema is detected.
    private void alignTextColumnIfNeeded(String columnName) {
        String dataTypeQuery = """
                SELECT data_type
                FROM information_schema.columns
                WHERE table_schema = ?
                  AND table_name = ?
                  AND column_name = ?
                """;

        List<String> dataTypes = jdbcTemplate.query(
                dataTypeQuery,
                (rs, rowNum) -> rs.getString("data_type"),
                SCHEMA_NAME,
                TABLE_NAME,
                columnName
        );

        if (dataTypes.isEmpty()) {
            log.warn("Schema alignment skipped: column {}.{}.{}, not found.", SCHEMA_NAME, TABLE_NAME, columnName);
            return;
        }

        String currentType = dataTypes.get(0);
        log.info("Schema inspection: {}.{}.{} has SQL type '{}'.", SCHEMA_NAME, TABLE_NAME, columnName, currentType);
        if (!"bytea".equalsIgnoreCase(currentType)) {
            return;
        }

        String alterSql = "ALTER TABLE " + SCHEMA_NAME + "." + TABLE_NAME
                + " ALTER COLUMN " + columnName + " TYPE text USING convert_from(" + columnName + ", 'UTF8')";

        try {
            jdbcTemplate.execute(alterSql);
            log.info("Schema alignment applied: {}.{}.{} converted from bytea to text.", SCHEMA_NAME, TABLE_NAME, columnName);
        } catch (DataAccessException ex) {
            log.error("Schema alignment failed for {}.{}.{}: {}", SCHEMA_NAME, TABLE_NAME, columnName, ex.getMessage());
            throw ex;
        }
    }
}
