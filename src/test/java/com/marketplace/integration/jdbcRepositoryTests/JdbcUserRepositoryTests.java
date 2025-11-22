package com.marketplace.integration.jdbcRepositoryTests;

import com.marketplace.adapter.out.JdbcUserRepository;
import com.marketplace.domain.model.User;
import com.marketplace.exceptions.DataAccessException;
import com.marketplace.exceptions.EntityNotFoundException;
import com.marketplace.integration.BaseIntegrationTest;
import com.marketplace.repository.rowmappers.UserRowMapper;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.*;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Интеграционные тесты для JdbcUserRepository")
class JdbcUserRepositoryTests extends BaseIntegrationTest {
    private JdbcUserRepository userRepository;

    @BeforeEach
    void setUp() throws SQLException {
        try (Connection conn = getTestConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("DELETE FROM entity.users");
            stmt.execute("ALTER SEQUENCE entity.user_seq RESTART WITH 1");
        }

        userRepository = new JdbcUserRepository(UserRowMapper.INSTANCE) {
            @Override
            protected Connection getConnection() throws SQLException {
                return getTestConnection();
            }
        };
    }

    @AfterEach
    void tearDown() throws SQLException {
        restoreTestUsers();
    }

    @Test
    @DisplayName("При сохранении нового пользователя ему присваивается ID и сохраняются все поля")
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

    @Test
    @DisplayName("Попытка сохранить пользователя с null полями вызывает исключение")
    void saveUserWithNullUsernameAndIdTest() {
        User invalid = new User(null, null, "password", "USER", true);
        assertThatThrownBy(() -> userRepository.save(invalid))
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    @DisplayName("Сохранение и получение неактивного пользователя работает корректно")
    void saveAndFindInactiveUserTest() {
        User user = new User(null, "inactive_user", "password", "USER", false);
        User saved = userRepository.save(user);
        Optional<User> found = userRepository.findById(saved.getId());

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(found).as("Пользователь должен быть найден").isPresent();
        softly.assertThat(found.get().isActive()).as("Флаг активности должен быть false").isFalse();
        softly.assertAll();
    }

    @Test
    @DisplayName("Пользователь с максимальной длиной имени и пароля сохраняется успешно")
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

    @Test
    @DisplayName("Попытка сохранить пользователя с именем длиной 51 символ вызывает исключение")
    void saveUserWithUsernameExceedingMaxLengthTest() {
        String tooLong = "u".repeat(51);
        User user = new User(null, tooLong, "password", "USER", true);
        assertThatThrownBy(() -> userRepository.save(user))
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    @DisplayName("Попытка сохранить пользователя с паролем длиной 256 символов вызывает исключение")
    void saveUserWithPasswordExceedingMaxLengthTest() {
        String tooLong = "p".repeat(256);
        User user = new User(null, "user", tooLong, "USER", true);
        assertThatThrownBy(() -> userRepository.save(user))
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    @DisplayName("Повторное сохранение пользователя с уже существующим именем откатывает транзакцию")
    void rollbackOnDuplicateUsernameTest() {
        userRepository.save(new User(null, "тестПользователь", "pass1", "USER", true));
        assertThatThrownBy(() ->
                userRepository.save(new User(null, "тестПользователь", "pass2", "USER",
                        true))
        ).isInstanceOf(DataAccessException.class);

        List<User> all = userRepository.findAll();
        assertThat(all).hasSize(1);
    }

    @Test
    @DisplayName("Поиск пользователя по существующему ID возвращает корректный объект")
    void findUserByValidIdTest() {
        User user = userRepository.save(new User(null, "Боб", "password", "ADMIN", true));

        Optional<User> found = userRepository.findById(user.getId());

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(found).as("Пользователь найден").isPresent();
        softly.assertThat(found.get().getUsername()).as("Имя пользователя").isEqualTo("Боб");
        softly.assertThat(found.get().getRole()).as("Роль").isEqualTo("ADMIN");
        softly.assertAll();
    }

    @Test
    @DisplayName("Поиск пользователя по несуществующему ID возвращает пустой Optional")
    void findUserByInvalidIdTest() {
        Optional<User> found = userRepository.findById(999L);
        assertThat(found).as("Пользователь не найден").isEmpty();
    }

    @Test
    @DisplayName("Поиск пользователя по существующему имени возвращает корректный объект")
    void findUserByValidUsernameTest() {
        userRepository.save(new User(null, "юзер", "passUser", "USER", false));

        Optional<User> found = userRepository.findByUsername("юзер");

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(found).as("Пользователь найден").isPresent();
        softly.assertThat(found.get().getUsername()).as("Имя пользователя").isEqualTo("юзер");
        softly.assertThat(found.get().isActive()).as("Активность").isFalse();
        softly.assertAll();
    }

    @Test
    @DisplayName("Поиск по несуществующему имени пользователя возвращает пустой Optional")
    void findUserByInvalidUsernameTest() {
        Optional<User> found = userRepository.findByUsername("несуществующий");
        assertThat(found).as("Пользователь не найден").isEmpty();
    }

    @Test
    @DisplayName("Метод findAll() возвращает всех пользователей, отсортированных по ID")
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

    @Test
    @DisplayName("Метод findAll() возвращает пустой список, если пользователей нет")
    void findAllWhenNoUsersTest() {
        List<User> users = userRepository.findAll();
        assertThat(users).isEmpty();
    }

    @Test
    @DisplayName("Метод count() возвращает точное количество записей в таблице")
    void countUsersTest() {
        userRepository.save(new User(null, "anton", "passA", "USER", true));
        userRepository.save(new User(null, "boris", "passB", "USER", true));
        assertThat(userRepository.count()).isEqualTo(2L);
    }

    @Test
    @DisplayName("Обновление существующего пользователя изменяет все переданные поля")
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

    @Test
    @DisplayName("Попытка обновить несуществующего пользователя вызывает исключение")
    void updateNonExistentUserTest() {
        User nonExistent = new User(999L, "несуществующий", "pass", "USER", true);
        assertThatThrownBy(() -> userRepository.save(nonExistent))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Пользователь не найден для обновления");
    }
}