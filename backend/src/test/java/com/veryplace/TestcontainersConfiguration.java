package com.veryplace;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.atomic.AtomicInteger;
import org.flywaydb.core.Flyway;
import org.springframework.boot.jdbc.autoconfigure.JdbcConnectionDetails;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * One PostgreSQL for the whole test run. Each app that starts gets its own database in it: a copy of one that has all
 * tables already.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    private static final AtomicInteger DATABASES = new AtomicInteger();

    @Bean
    JdbcConnectionDetails database() throws SQLException {
        String name = "app_" + DATABASES.incrementAndGet();

        // Not the database with the tables, because PostgreSQL copies it only while nobody uses it.
        try (Connection connection = DriverManager.getConnection(
                        urlOf("postgres"), Server.POSTGRES.getUsername(), Server.POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            statement.execute("CREATE DATABASE %s TEMPLATE %s".formatted(name, Server.POSTGRES.getDatabaseName()));
        }

        return new Database(urlOf(name), Server.POSTGRES.getUsername(), Server.POSTGRES.getPassword());
    }

    private static String urlOf(String database) {
        return "jdbc:postgresql://%s:%d/%s"
                .formatted(Server.POSTGRES.getHost(), Server.POSTGRES.getMappedPort(5432), database);
    }

    private record Database(String getJdbcUrl, String getUsername, String getPassword)
            implements JdbcConnectionDetails {}

    /** Starts with the first test that needs it. Testcontainers removes it after the run. */
    private static class Server {

        static final PostgreSQLContainer POSTGRES = start();

        @SuppressWarnings("resource")
        private static PostgreSQLContainer start() {
            var postgres = new PostgreSQLContainer(DockerImageName.parse("postgres:18-alpine"))
                    // A test database never has to survive a crash. Several apps are connected at the same time.
                    .withCommand("postgres", "-c", "fsync=off", "-c", "max_connections=300");
            postgres.start();

            Flyway.configure()
                    .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
                    .load()
                    .migrate();

            return postgres;
        }
    }
}
