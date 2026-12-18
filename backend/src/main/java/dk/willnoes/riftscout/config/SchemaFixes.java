package dk.willnoes.riftscout.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Small schema changes that Hibernate's ddl-auto=update can't make on an existing database.
 * Each statement is safe to run on every start; failures are logged and the app carries on.
 */
@Component
@Order(0)
public class SchemaFixes implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SchemaFixes.class);

    private static final String[] STATEMENTS = {
            // Drafts may have a side without a tracked team ("just enemy")
            "ALTER TABLE draft ALTER COLUMN blue_team_id DROP NOT NULL",
            "ALTER TABLE draft ALTER COLUMN red_team_id DROP NOT NULL",
    };

    private final JdbcTemplate jdbc;

    public SchemaFixes(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        for (String sql : STATEMENTS) {
            try {
                jdbc.execute(sql);
            } catch (RuntimeException e) {
                log.warn("Schema fix failed ({}): {}", sql, e.getMessage());
            }
        }
    }
}
