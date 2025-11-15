package com.marketplace.integration;

import com.marketplace.adapter.out.JdbcAuditRepository;
import com.marketplace.domain.model.AuditLog;
import com.marketplace.liquibase.LiquibaseMigrationRunner;
import com.marketplace.repository.rowmappers.AuditLogRowMapper;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.*;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Интеграционные тесты репозитория аудита. Тесты проверяют корректность работы с реальной PostgreSQL-базой данных,
 * запущенной в Docker-контейнере через Testcontainers.
 */
@Testcontainers
class JdbcAuditRepositoryTests {

    /**
     * Testcontainers-контейнер с PostgreSQL.
     * Используется один контейнер на весь класс для ускорения выполнения.
     */
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15")
            .withDatabaseName("testdb")
            .withUsername("testuser")
            .withPassword("testpass");

    /**
     * Тестируемый репозиторий аудита, настроенный на подключение к контейнеру.
     */
    private JdbcAuditRepository auditRepository;

    /**
     * Подготавливает среду перед каждым тестом:
     * Применяет Liquibase-миграции;
     * Очищает таблицу service.audit_log и сбрасывает sequence;
     * Создаёт репозиторий с подключением к контейнеру.
     */
    @BeforeEach
    void setUp() throws SQLException {
        try (Connection conn = DriverManager.getConnection(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())) {
            LiquibaseMigrationRunner.runMigrations(conn, "service",
                    "db/changelog/db.changelog-master.xml");
        }

        try (Connection conn = DriverManager.getConnection(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
             Statement stmt = conn.createStatement()) {
            stmt.execute("DELETE FROM service.audit_log");
            stmt.execute("ALTER SEQUENCE service.audit_seq RESTART WITH 1");
        }

        auditRepository = new JdbcAuditRepository(AuditLogRowMapper.INSTANCE) {
            @Override
            protected Connection getConnection() throws SQLException {
                return DriverManager.getConnection(
                        postgres.getJdbcUrl(),
                        postgres.getUsername(),
                        postgres.getPassword()
                );
            }
        };
    }

    /**
     * Проверяет, что запись аудита сохраняется и получает уникальный ID через sequence.
     */
    @Test
    void saveAuditLogWithGeneratedIdTest() {
        AuditLog log = new AuditLog(1L, "admin", "LOGIN", "User", 1L);

        AuditLog saved = auditRepository.save(log);

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(saved.getId()).as("ID").isNotNull().isPositive();
        softly.assertThat(saved.getUserId()).as("user ID").isEqualTo(1L);
        softly.assertThat(saved.getUsername()).as("username").isEqualTo("admin");
        softly.assertThat(saved.getAction()).as("action").isEqualTo("LOGIN");
        softly.assertThat(saved.getEntityType()).as("entity type").isEqualTo("User");
        softly.assertThat(saved.getEntityId()).as("entity ID").isEqualTo(1L);
        softly.assertThat(saved.getTimestamp()).as("timestamp").isNotNull();
        softly.assertAll();
    }

    /**
     * Проверяет, что поиск по ID пользователя возвращает записи, отсортированные по времени в порядке убывания.
     */
    @Test
    void findByUserIdOrderedByTimestampDescTest() {
        auditRepository.save(new AuditLog(1L, "admin", "LOGIN", "User", 1L));
        auditRepository.save(new AuditLog(1L, "admin", "CREATE_PRODUCT", "Product",
                100L));

        List<AuditLog> logs = auditRepository.findByUserId(1L);

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(logs).as("logs list").hasSize(2);
        softly.assertThat(logs.get(0).getAction()).as("Первое действие").
                isEqualTo("CREATE_PRODUCT");
        softly.assertThat(logs.get(1).getAction()).as("Второе действие").isEqualTo("LOGIN");
        softly.assertAll();
    }

    /**
     * Проверяет, что поиск по имени пользователя корректно выполняет JOIN с таблицей entity.users и возвращает записи
     * с правильным username.
     */
    @Test
    void findByUsernameWithUsernameFromJoinTest() {
        auditRepository.save(new AuditLog(1L, "admin", "LOGOUT", "User", 1L));

        List<AuditLog> logs = auditRepository.findByUsername("admin");

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(logs).as("logs list").isNotEmpty();
        softly.assertThat(logs.get(0).getUsername()).as("username из таблицы users").isEqualTo("admin");
        softly.assertThat(logs.get(0).getUserId()).as("user ID").isEqualTo(1L);
        softly.assertAll();
    }

    /**
     * Проверяет, что метод findAll() возвращает все записи, отсортированные по ID по возрастанию.
     */
    @Test
    void findAllAuditLogsOrderedByIdAscTest() {
        auditRepository.save(new AuditLog(1L, "admin", "ACTION1", "User", 1L));
        auditRepository.save(new AuditLog(2L, "user", "ACTION2", "User", 2L));

        List<AuditLog> logs = auditRepository.findAll();

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(logs).as("logs list").hasSize(2);
        softly.assertThat(logs.get(0).getId()).as("Первый ID").isLessThan(logs.get(1).getId());
        softly.assertAll();
    }

    /**
     * Проверяет, что поиск по несуществующему ID пользователя возвращает пустой список.
     */
    @Test
    void searchAuditLogsWithInvalidUserIdTest() {
        List<AuditLog> logs = auditRepository.findByUserId(999L);
        assertThat(logs).isEmpty();
    }

    /**
     * Проверяет, что поиск по несуществующему имени пользователя возвращает пустой список.
     */
    @Test
    void searchAuditLogsWithInvalidUsernameTest() {
        List<AuditLog> logs = auditRepository.findByUsername("несуществующий");
        assertThat(logs).isEmpty();
    }

    /**
     * Проверяет, что sequence генерирует строго монотонно возрастающие ID.
     */
    @Test
    void useAuditSequenceForIdGenerationTest() {
        AuditLog log1 = new AuditLog(1L, "admin", "ACTION", "User", 1L);
        AuditLog log2 = new AuditLog(1L, "admin", "ACTION", "User", 1L);

        AuditLog saved1 = auditRepository.save(log1);
        AuditLog saved2 = auditRepository.save(log2);

        assertThat(saved2.getId()).isEqualTo(saved1.getId() + 1);
    }

    /**
     * Проверяет, что метод findByUsername возвращает username из таблицы entity.users, а не из колонки username
     * в audit_log.
     */
    @Test
    void useUsernameFromUsersTableTest() throws SQLException {
        try (Connection conn = getConnectionFromTestContainer();
             PreparedStatement stmt = conn.prepareStatement(
                     "INSERT INTO service.audit_log (user_id, username, action, entity_type, entity_id, timestamp) " +
                             "VALUES (1, 'audit_admin', 'TEST', 'User', 1, CURRENT_TIMESTAMP)")) {
            stmt.execute();
        }

        List<AuditLog> logs = auditRepository.findByUsername("admin");
        assertThat(logs).isNotEmpty();
        assertThat(logs.get(0).getUsername()).isEqualTo("admin");
    }

    /**
     * Вспомогательный метод для получения подключения к контейнеру для прямого SQL.
     */
    private Connection getConnectionFromTestContainer() throws SQLException {
        return DriverManager.getConnection(
                postgres.getJdbcUrl(),
                postgres.getUsername(),
                postgres.getPassword()
        );
    }
}