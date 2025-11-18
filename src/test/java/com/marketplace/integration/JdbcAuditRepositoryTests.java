package com.marketplace.integration;

import com.marketplace.adapter.out.JdbcAuditRepository;
import com.marketplace.domain.model.AuditLog;
import com.marketplace.repository.rowmappers.AuditLogRowMapper;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.*;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@DisplayName("Интеграционные тесты для JdbcAuditRepository")
class JdbcAuditRepositoryTests extends BaseIntegrationTest {

    private JdbcAuditRepository auditRepository;

    private static final AuditLog ADMIN_LOGIN_LOG =
            new AuditLog(1L, "admin", "LOGIN", "User", 1L);

    private static final AuditLog ADMIN_LOGOUT_LOG =
            new AuditLog(1L, "admin", "LOGOUT", "User", 1L);

    private static final AuditLog USER_ACTION_LOG =
            new AuditLog(2L, "user", "ACTION2", "User", 2L);

    private static final AuditLog GENERIC_ACTION_LOG =
            new AuditLog(1L, "admin", "ACTION", "User", 1L);

    @BeforeEach
    void setUp() throws SQLException {
        try (Connection conn = getTestConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("DELETE FROM service.audit_log");
            stmt.execute("ALTER SEQUENCE service.audit_seq RESTART WITH 1");

            stmt.execute("DELETE FROM entity.users");
            stmt.execute("ALTER SEQUENCE entity.user_seq RESTART WITH 1");

            stmt.execute("""
                    INSERT INTO entity.users (username, password, role, is_active)
                    VALUES ('admin', 'admin123', 'ADMIN', true),
                           ('user', 'user123', 'USER', true)
                    """);
        }

        auditRepository = new JdbcAuditRepository(AuditLogRowMapper.INSTANCE) {
            @Override
            protected Connection getConnection() throws SQLException {
                return getTestConnection();
            }
        };
    }

    @Test
    @DisplayName("Запись аудита сохраняется и получает уникальный ID через sequence")
    void saveAuditLogWithGeneratedIdTest() {
        AuditLog saved = auditRepository.save(ADMIN_LOGIN_LOG);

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

    @Test
    @DisplayName("Поиск по ID пользователя возвращает записи, отсортированные по времени убывания")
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

    @Test
    @DisplayName("Поиск по имени пользователя выполняет JOIN с таблицей users и возвращает корректное имя")
    void findByUsernameWithUsernameFromJoinTest() {
        auditRepository.save(ADMIN_LOGOUT_LOG);

        List<AuditLog> logs = auditRepository.findByUsername("admin");

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(logs).as("logs list").isNotEmpty();
        softly.assertThat(logs.get(0).getUsername()).as("username из таблицы users").isEqualTo("admin");
        softly.assertThat(logs.get(0).getUserId()).as("user ID").isEqualTo(1L);
        softly.assertAll();
    }

    @Test
    @DisplayName("Метод findAll() возвращает все записи, отсортированные по ID по возрастанию")
    void findAllAuditLogsOrderedByIdAscTest() {
        auditRepository.save(ADMIN_LOGIN_LOG);
        auditRepository.save(USER_ACTION_LOG);

        List<AuditLog> logs = auditRepository.findAll();

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(logs).as("logs list").hasSize(2);
        softly.assertThat(logs.get(0).getId()).as("Первый ID").isLessThan(logs.get(1).getId());
        softly.assertAll();
    }

    @Test
    @DisplayName("Поиск по несуществующему ID пользователя возвращает пустой список")
    void searchAuditLogsWithInvalidUserIdTest() {
        List<AuditLog> logs = auditRepository.findByUserId(999L);
        assertThat(logs).isEmpty();
    }

    @Test
    @DisplayName("Поиск по несуществующему имени пользователя возвращает пустой список")
    void searchAuditLogsWithInvalidUsernameTest() {
        List<AuditLog> logs = auditRepository.findByUsername("несуществующий");
        assertThat(logs).isEmpty();
    }

    @Test
    @DisplayName("Sequence генерирует строго монотонно возрастающие ID")
    void useAuditSequenceForIdGenerationTest() {
        AuditLog saved1 = auditRepository.save(GENERIC_ACTION_LOG);
        AuditLog saved2 = auditRepository.save(GENERIC_ACTION_LOG);

        assertThat(saved2.getId()).isEqualTo(saved1.getId() + 1);
    }

    @Test
    @DisplayName("Метод findByUsername возвращает имя из таблицы entity.users")
    void useUsernameFromUsersTableTest() throws SQLException {
        try (Connection conn = getTestConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     "INSERT INTO service.audit_log (user_id, username, action, entity_type, entity_id, timestamp) " +
                             "VALUES (1, 'audit_admin', 'TEST', 'User', 1, CURRENT_TIMESTAMP)")) {
            stmt.execute();
        }

        List<AuditLog> logs = auditRepository.findByUsername("admin");
        assertThat(logs).isNotEmpty();
        assertThat(logs.get(0).getUsername()).isEqualTo("admin");
    }
}