package com.marketplace.integration;

import com.marketplace.config.DataSourceConfig;
import com.marketplace.config.LiquibaseConfig;
import org.junit.jupiter.api.BeforeAll;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.testcontainers.containers.PostgreSQLContainer;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Базовый абстрактный класс для всех интеграционных тестов, использующих Testcontainers и Spring.
 */
@SpringJUnitConfig(classes = {DataSourceConfig.class, LiquibaseConfig.class})
public abstract class BaseIntegrationTest {

    protected static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15")
            .withDatabaseName("testdb")
            .withUsername("testuser")
            .withPassword("testpass");

    /**
     * Регистрирует динамические свойства Spring, которые будут использоваться для настройки подключения к БД и Liquibase
     * во время выполнения тестов.
     *
     * @param registry реестр динамических свойств, предоставляемый Spring TestContext
     */
    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");

        registry.add("spring.liquibase.change-log", () -> "classpath:db/changelog/db.changelog-master.xml");
        registry.add("spring.liquibase.default-schema", () -> "service");
        registry.add("spring.liquibase.liquibase-schema", () -> "service");
        registry.add("spring.liquibase.enabled", () -> "true");
    }

    /**
     * Выполняет однократную инициализацию тестовой базы данных перед запуском всех тестов.
     */
    @BeforeAll
    static void setUpDatabase() {
        postgres.start();
        createSchemas();
    }

    /**
     * Создает необходимые схемы в базе данных перед запуском Liquibase.
     */
    static void createSchemas() {
        try (Connection conn = DriverManager.getConnection(
                postgres.getJdbcUrl(),
                postgres.getUsername(),
                postgres.getPassword());
             Statement stmt = conn.createStatement()) {

            stmt.execute("CREATE SCHEMA IF NOT EXISTS entity");
            stmt.execute("CREATE SCHEMA IF NOT EXISTS service");
            stmt.execute("CREATE SCHEMA IF NOT EXISTS audit");

            System.out.println("Database schemas created successfully");

        } catch (SQLException e) {
            throw new RuntimeException("Failed to create database schemas", e);
        }
    }

    /**
     * Восстанавливает стандартных пользователей в базе данных.
     */
    protected void restoreTestUsers(JdbcTemplate jdbcTemplate) {
        jdbcTemplate.update("DELETE FROM entity.users WHERE id IN (1, 2)");

        jdbcTemplate.update("""
                INSERT INTO entity.users (id, username, password, role, created_at) 
                VALUES 
                (1, 'admin', 'adminPass', 'ADMIN', CURRENT_TIMESTAMP),
                (2, 'user', 'userPass', 'USER', CURRENT_TIMESTAMP)
                ON CONFLICT (id) DO UPDATE SET
                    username = EXCLUDED.username,
                    password = EXCLUDED.password,
                    role = EXCLUDED.role
                """);
    }

    /**
     * Создает JdbcTemplate для тестовой базы данных.
     */
    protected JdbcTemplate createJdbcTemplate(DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }
}