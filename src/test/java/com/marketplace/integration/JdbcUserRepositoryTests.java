package com.marketplace.integration;

import com.marketplace.adapter.out.JdbcUserRepository;
import com.marketplace.domain.model.User;
import com.marketplace.liquibase.LiquibaseMigrationRunner;
import com.marketplace.repository.rowmappers.UserRowMapper;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Интеграционные тесты для репозитория пользователей. Проверяют корректность работы с реальной PostgreSQL-базой данных,
 * запущенной в Docker-контейнере через Testcontainers.
 */
@Testcontainers
class JdbcUserRepositoryTests {

    /**
     * Testcontainers-контейнер с PostgreSQL. Используется один контейнер на весь класс для ускорения выполнения.
     */
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15")
            .withDatabaseName("testdb")
            .withUsername("testuser")
            .withPassword("testpass");

    private JdbcUserRepository userRepository;

    /**
     * Подготавливает среду перед каждым тестом:
     * - применяет Liquibase-миграции;
     * - очищает таблицу entity.users и сбрасывает sequence;
     * - создаёт репозиторий с подключением к контейнеру.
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
            stmt.execute("DELETE FROM entity.users");
            stmt.execute("ALTER SEQUENCE entity.user_seq RESTART WITH 1");
        }

        userRepository = new JdbcUserRepository(UserRowMapper.INSTANCE) {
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
     * Проверяет, что при сохранении нового пользователя ему присваивается уникальный ID через sequence, и все поля
     * сохраняются корректно.
     */
    @Test
    void saveNewUserWithGeneratedIdTest() {
        User user = new User(null, "имя", "secret123", "USER", true);

        User saved = userRepository.save(user);

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(saved.getId()).as("ID").isNotNull().isPositive();
        softly.assertThat(saved.getUsername()).as("Имя пользователя").isEqualTo("имя");
        softly.assertThat(saved.getPassword()).as("Пароль").isEqualTo("secret123");
        softly.assertThat(saved.getRole()).as("Роль").isEqualTo("USER");
        softly.assertThat(saved.isActive()).as("Активность").isTrue();
        softly.assertAll();
    }

    /**
     * Проверяет, что попытка сохранить пользователя с null полями приводит к исключению.
     */
    @Test
    void saveUserWithNullUsernameAndIdTest() {
        User invalid = new User(null, null, "password", "USER", true);
        assertThatThrownBy(() -> userRepository.save(invalid))
                .isInstanceOf(RuntimeException.class);
    }

    /**
     * Проверяет корректное сохранение и последующее получение неактивного пользователя.
     */
    @Test
    void saveAndFindInactiveUserTest() {
        User user = new User(null, "inactive_user", "password", "USER", false);
        User saved = userRepository.save(user);
        Optional<User> found = userRepository.findById(saved.getId());

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(found).as("Пользователь должен быть найден").isPresent();
        softly.assertThat(found.get().isActive()).as("Флаг активности должен быть false").isFalse();
        softly.assertAll();
    }

    /**
     * Проверяет, что репозиторий корректно сохраняет пользователя с максимальной допустимой длиной имени и пароля.
     */
    @Test
    void saveUserWithMaxLengthFieldsTest() {
        String longUsername = "u".repeat(50);
        String longPassword = "p".repeat(255);
        User user = new User(null, longUsername, longPassword, "USER", true);
        User saved = userRepository.save(user);

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(saved.getUsername()).as("Длина имени пользователя").hasSize(50);
        softly.assertThat(saved.getPassword()).as("Длина пароля").hasSize(255);
        softly.assertAll();
    }

    /**
     * Проверяет, что попытка сохранить пользователя с именем длиной 51 символ вызывает исключение.
     */
    @Test
    void saveUserWithUsernameExceedingMaxLengthTest() {
        String tooLong = "u".repeat(51);
        User user = new User(null, tooLong, "password", "USER", true);
        assertThatThrownBy(() -> userRepository.save(user))
                .isInstanceOf(RuntimeException.class);
    }

    /**
     * Проверяет, что попытка сохранить пользователя с паролем длиной 256 символов вызывает исключение.
     */
    @Test
    void saveUserWithPasswordExceedingMaxLengthTest() {
        String tooLong = "p".repeat(256);
        User user = new User(null, "user", tooLong, "USER", true);
        assertThatThrownBy(() -> userRepository.save(user))
                .isInstanceOf(RuntimeException.class);
    }

    /**
     * Проверяет, что при попытке сохранить второго пользователя с уже существующим именем, транзакция откатывается,
     * и в таблице остаётся только один исходный пользователь.
     */
    @Test
    void rollbackOnDuplicateUsernameTest() {
        userRepository.save(new User(null, "тестПользователь", "pass1", "USER", true));
        assertThatThrownBy(() ->
                userRepository.save(new User(null, "тестПользователь", "pass2", "USER",
                        true))
        ).isInstanceOf(RuntimeException.class);

        List<User> all = userRepository.findAll();
        assertThat(all).hasSize(1);
    }

    /**
     * Проверяет, что поиск пользователя по существующему ID возвращает корректный объект.
     */
    @Test
    void findUserByValidIdTest() {
        User user = userRepository.save(new User(null, "Боб", "password", "ADMIN", true));

        Optional<User> found = userRepository.findById(user.getId());

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(found).as("Пользователь найден").isPresent();
        softly.assertThat(found.get().getUsername()).as("Имя пользователя").isEqualTo("Боб");
        softly.assertThat(found.get().getRole()).as("Роль").isEqualTo("ADMIN");
        softly.assertAll();
    }

    /**
     * Проверяет, что поиск пользователя по несуществующему ID возвращает пустой Optional.
     */
    @Test
    void findUserByInvalidIdTest() {
        Optional<User> found = userRepository.findById(999L);
        assertThat(found).as("Пользователь не найден").isEmpty();
    }

    /**
     * Проверяет, что поиск пользователя по существующему имени возвращает корректный объект.
     */
    @Test
    void findUserByValidUsernameTest() {
        userRepository.save(new User(null, "юзер", "passUser", "USER", false));

        Optional<User> found = userRepository.findByUsername("юзер");

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(found).as("Пользователь найден").isPresent();
        softly.assertThat(found.get().getUsername()).as("Имя пользователя").isEqualTo("юзер");
        softly.assertThat(found.get().isActive()).as("Активность").isFalse();
        softly.assertAll();
    }

    /**
     * Проверяет, что поиск по несуществующему имени пользователя возвращает пустой Optional.
     */
    @Test
    void findUserByInvalidUsernameTest() {
        Optional<User> found = userRepository.findByUsername("несуществующий");
        assertThat(found).as("Пользователь не найден").isEmpty();
    }

    /**
     * Проверяет, что метод findAll() возвращает всех пользователей, отсортированных по ID.
     */
    @Test
    void findAllUsersTest() {
        userRepository.save(new User(null, "user1", "pass1", "USER", true));
        userRepository.save(new User(null, "user2", "pass2", "ADMIN", true));

        List<User> users = userRepository.findAll();

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(users).as("Все пользователи").hasSize(2);
        softly.assertThat(users).as("Имена пользователей")
                .extracting(User::getUsername)
                .containsExactlyInAnyOrder("user1", "user2");
        softly.assertAll();
    }

    /**
     * Проверяет, что findAll() возвращает пустой список, если пользователей нет.
     */
    @Test
    void findAllWhenNoUsersTest() {
        List<User> users = userRepository.findAll();
        assertThat(users).isEmpty();
    }

    /**
     * Проверяет, что метод count() возвращает точное количество записей в таблице.
     */
    @Test
    void countUsersTest() {
        userRepository.save(new User(null, "anton", "passA", "USER", true));
        userRepository.save(new User(null, "boris", "passB", "USER", true));
        assertThat(userRepository.count()).isEqualTo(2L);
    }

    /**
     * Проверяет, что обновление существующего пользователя изменяет все переданные поля.
     */
    @Test
    void updateUserTest() {
        User saved = userRepository.save(new User(null, "староеИмя", "oldPass", "USER",
                true));
        User updated = new User(saved.getId(), "новоеИмя", "newPass", "ADMIN", false);

        User result = userRepository.save(updated);

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(result.getUsername()).as("Новое имя").isEqualTo("новоеИмя");
        softly.assertThat(result.getPassword()).as("Новый пароль").isEqualTo("newPass");
        softly.assertThat(result.getRole()).as("Новая роль").isEqualTo("ADMIN");
        softly.assertThat(result.isActive()).as("Активность").isFalse();
        softly.assertAll();
    }

    /**
     * Проверяет, что при попытке обновить несуществующего пользователя выбрасывается исключение.
     */
    @Test
    void updateNonExistentUserTest() {
        User nonExistent = new User(999L, "несуществующий", "pass", "USER", true);
        assertThatThrownBy(() -> userRepository.save(nonExistent))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Пользователь не найден для обновления");
    }
}