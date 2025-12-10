package com.marketplace.integration;

import com.marketplace.ProductCatalogServiceApplication;
import org.junit.jupiter.api.BeforeAll;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.containers.PostgreSQLContainer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.NONE;

/**
 * Базовый абстрактный класс для всех интеграционных тестов, использующих Testcontainers и полный Spring Boot контекст.
 * Обеспечивает изолированную PostgreSQL-базу с предварительно созданными схемами и применённым Liquibase-чейнджлогом.
 */
@SpringBootTest(
        classes = ProductCatalogServiceApplication.class,
        webEnvironment = NONE
)
@Testcontainers
public abstract class BaseIntegrationTest {

    /**
     * Общий экземпляр контейнера PostgreSQL, используемый всеми тестами. Запускается один раз перед всеми тестами
     * благодаря статической инициализации.
     */
    protected static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15")
            .withDatabaseName("testdb")
            .withUsername("testuser")
            .withPassword("testpass");

    /**
     * Регистрирует динамические свойства Spring, которые переопределяют настройки подключения к БД и Liquibase для
     * тестового окружения. Использует URL, логин и пароль из запущенного Testcontainer-а.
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
        registry.add("spring.liquibase.default-schema", () -> "entity");
        registry.add("spring.liquibase.liquibase-schema", () -> "service");
        registry.add("spring.liquibase.enabled", () -> "true");
    }

    /**
     * Выполняет однократную инициализацию тестовой базы данных перед запуском всех тестов - запускает
     * PostgreSQL-контейнер через Testcontainers и создаёт нужные схемы.
     */
    @BeforeAll
    static void setUpDatabase() {
        postgres.start();
        createSchemas();
    }

    /**
     * Создаёт схемы базы данных, необходимые для работы приложения. Выполняется напрямую через JDBC-соединение, до
     * запуска Liquibase.
     *
     * @throws RuntimeException при ошибке бд
     */
    static void createSchemas() {
        try (Connection conn = DriverManager.getConnection(
                postgres.getJdbcUrl(),
                postgres.getUsername(),
                postgres.getPassword());
             Statement stmt = conn.createStatement()) {

            stmt.execute("CREATE SCHEMA IF NOT EXISTS entity");
            stmt.execute("CREATE SCHEMA IF NOT EXISTS service");

        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при создании схем базы данных", e);
        }
    }

    /**
     * Восстанавливает стандартный набор тестовых пользователей в таблице. Удаляет существующих пользователей с ID 1 и 2,
     * затем вставляет заново.
     *
     * @param jdbcTemplate шаблон JDBC для выполнения SQL-запросов
     */
    protected void restoreTestUsers(JdbcTemplate jdbcTemplate) {
        jdbcTemplate.update("DELETE FROM entity.users WHERE id IN (1, 2)");
        jdbcTemplate.update("""
                INSERT INTO entity.users (id, username, password, role, created_at)
                VALUES 
                    (1, 'admin', 'adminPass', 'ADMIN', CURRENT_TIMESTAMP),
                    (2, 'user', 'userPass', 'USER', CURRENT_TIMESTAMP)
                """);
    }

    /**
     * Возвращает экземпляр {@link JdbcTemplate}, автоматически настроенный Spring для тестовой БД. Гарантирует, что все
     * операции выполняются в том же контексте, что и тестируемое приложение.
     *
     * @param jdbcTemplate инжектированный шаблон JDBC
     * @return шаблон для выполнения SQL-запросов
     */
    @Autowired
    protected JdbcTemplate jdbcTemplate(JdbcTemplate jdbcTemplate) {
        return jdbcTemplate;
    }
}