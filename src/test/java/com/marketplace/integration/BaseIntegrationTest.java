package com.marketplace.integration;

import com.marketplace.liquibase.LiquibaseMigrationRunner;
import org.junit.jupiter.api.BeforeAll;
import org.testcontainers.containers.PostgreSQLContainer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Базовый абстрактный класс для всех интеграционных тестов, использующих Testcontainers. Обеспечивает единую точку
 * инициализации.
 */
public abstract class BaseIntegrationTest {

    protected static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15")
            .withDatabaseName("testdb")
            .withUsername("testuser")
            .withPassword("testpass");

    /**
     * Выполняет однократную инициализацию тестовой базы данных перед запуском всех тестов.
     *
     * @throws SQLException если не удаётся установить соединение с БД или выполнить миграции
     */
    @BeforeAll
    static void setUpDatabase() throws SQLException {
        postgres.start();

        try (Connection conn = DriverManager.getConnection(
                postgres.getJdbcUrl(),
                postgres.getUsername(),
                postgres.getPassword())) {
            LiquibaseMigrationRunner.runMigrations(conn, "service",
                    "db/changelog/db.changelog-master.xml");
        }
    }

    /**
     * Восстанавливает стандартных пользователей в базе данных. Используется для подготовки предсказуемого
     * состояния базы данных перед каждым тестом.
     *
     * @throws SQLException если произошла ошибка при выполнении SQL запросов
     */
    protected void restoreTestUsers() throws SQLException {
        try (Connection conn = getTestConnection();
             Statement stmt = conn.createStatement()) {

            stmt.execute("DELETE FROM entity.users WHERE id IN (1, 2)");

            stmt.execute("""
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
    }

    /**
     * Возвращает соединение с тестовой базой данных в запущенном контейнере.
     *
     * @return активное соединение с тестовой БД
     * @throws SQLException если не удаётся установить соединение
     */
    protected static Connection getTestConnection() throws SQLException {
        return DriverManager.getConnection(
                postgres.getJdbcUrl(),
                postgres.getUsername(),
                postgres.getPassword()
        );
    }
}