package com.bakeyourtrip.testsupport;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

/**
 * Base for tests that need the whole application against a real Postgres 16.
 *
 * <p>The container is set up with {@code db/init/01-init.sh}, so the {@code byt_app} owner role and the
 * {@code ops_readonly} role exist exactly as in the compose stack, and Flyway runs V1 to V7 as {@code byt_app}.
 * One container and one application context are shared by every subclass; tests that write data should roll back
 * ({@code @Transactional}) or clean up after themselves.
 */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class AbstractDbTest {

    public static final String APP_USER = "byt_app";
    public static final String APP_PASSWORD = "byt_app";
    public static final String OPS_USER = "ops_readonly";
    public static final String OPS_PASSWORD = "ops_readonly";

    private static final PostgreSQLContainer<?> PG = new PostgreSQLContainer<>("postgres:16")
            .withEnv("BYT_DB_PASSWORD", APP_PASSWORD)
            .withEnv("OPS_READONLY_PASSWORD", OPS_PASSWORD)
            .withCopyFileToContainer(
                    MountableFile.forHostPath(Path.of("..", "db", "init", "01-init.sh").toAbsolutePath().normalize(), 0755),
                    "/docker-entrypoint-initdb.d/01-init.sh")
            .withCommand("postgres", "-c", "timezone=Asia/Kolkata", "-c", "fsync=off");

    static {
        PG.start();
    }

    @Autowired
    protected JdbcTemplate jdbc;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", AbstractDbTest::jdbcUrl);
        registry.add("spring.datasource.username", () -> APP_USER);
        registry.add("spring.datasource.password", () -> APP_PASSWORD);
        registry.add("byt.security.issuer", () -> "http://keycloak.test/realms/byt");
        registry.add("byt.security.public-issuer", () -> "http://localhost:8180/realms/byt");
    }

    public static String jdbcUrl() {
        return "jdbc:postgresql://" + PG.getHost() + ":" + PG.getMappedPort(5432) + "/byt";
    }

    /** A plain connection as the reporting role. */
    public static Connection opsReadonlyConnection() throws SQLException {
        return DriverManager.getConnection(jdbcUrl(), OPS_USER, OPS_PASSWORD);
    }
}
