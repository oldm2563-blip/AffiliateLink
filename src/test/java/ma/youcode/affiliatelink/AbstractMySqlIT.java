
package ma.youcode.affiliatelink;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.springframework.jdbc.core.ConnectionCallback;

import java.sql.Statement;

public abstract class AbstractMySqlIT {

    static final MySQLContainer<?> mysql =
            new MySQLContainer<>("mysql:latest")
                    .withDatabaseName("mydatabase")
                    .withUsername("myuser")
                    .withPassword("secret");

    static {
        mysql.start();
    }

    @DynamicPropertySource
    static void configureDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
    }

    protected void cleanDatabase(JdbcTemplate jdbcTemplate) {
        jdbcTemplate.execute((ConnectionCallback<Void>) connection -> {
            try (Statement statement = connection.createStatement()) {

                statement.execute("SET FOREIGN_KEY_CHECKS = 0");

                String[] tables = {
                        "security_refresh_tokens",
                        "security_users",
                        "offre_tags",
                        "campaigns",
                        "offres",
                        "tags",
                        "profile_admins",
                        "profile_advertisers",
                        "profile_publishers",
                        "profile",
                        "event_publication"
                };

                for (String table : tables) {
                    statement.execute("TRUNCATE TABLE " + table);
                }

            } finally {
                try (Statement statement = connection.createStatement()) {
                    statement.execute("SET FOREIGN_KEY_CHECKS = 1");
                }
            }

            return null;
        });
    }
}
