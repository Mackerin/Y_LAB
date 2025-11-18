package com.marketplace.integration;

import com.marketplace.liquibase.LiquibaseMigrationRunner;
import org.junit.jupiter.api.BeforeAll;
import org.testcontainers.containers.PostgreSQLContainer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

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