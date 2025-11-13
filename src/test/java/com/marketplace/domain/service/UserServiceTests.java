package com.marketplace.domain.service;

import com.marketplace.application.port.out.UserRepository;
import com.marketplace.domain.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.SoftAssertions.assertSoftly;
import static org.mockito.Mockito.*;

/**
 * Набор unit-тестов для UserService.
 * Проверяет логику аутентификации, авторизации и управления сессией пользователя.
 */
@ExtendWith(MockitoExtension.class)
class UserServiceTests {
    @Mock
    private UserRepository userRepository;
    private UserService userService;

    /**
     * Инициализирует тестовые зависимости перед каждым тестом.
     */
    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository);
    }

    /**
     * Проверяет, что при вводе корректных учётных данных вход в систему проходит успешно.
     */
    @Test
    void validCredentialsTest() {
        String username = "admin";
        String password = "admin123";
        User user = new User(1L, username, password, "ADMIN");
        when(userRepository.findByUsername(username)).thenReturn(Optional.of(user));

        boolean result = userService.login(username, password);

        assertSoftly(softly -> {
            softly.assertThat(result)
                    .as("Результат входа должен быть успешным")
                    .isTrue();

            softly.assertThat(userService.isLoggedIn())
                    .as("Пользователь должен считаться авторизованным")
                    .isTrue();

            softly.assertThat(userService.isAdmin())
                    .as("Пользователь должен иметь права администратора")
                    .isTrue();

            softly.assertThat(userService.getActiveUsersCount())
                    .as("Счётчик активных пользователей должен быть равен 1")
                    .isEqualTo(1);
        });
    }

    /**
     * Проверяет, что при вводе неверного пароля вход в систему не выполняется.
     */
    @Test
    void invalidPasswordTest() {
        String username = "admin";
        String correctPassword = "correctPass";
        User user = new User(1L, username, correctPassword, "ADMIN");
        when(userRepository.findByUsername(username)).thenReturn(Optional.of(user));

        boolean result = userService.login(username, "wrongPass");

        assertSoftly(softly -> {
            softly.assertThat(result)
                    .as("Результат входа должен быть неуспешным при неверном пароле")
                    .isFalse();

            softly.assertThat(userService.isLoggedIn())
                    .as("Пользователь не должен считаться авторизованным")
                    .isFalse();

            softly.assertThat(userService.getActiveUsersCount())
                    .as("Счётчик активных пользователей должен оставаться равным 0")
                    .isEqualTo(0);
        });
    }

    /**
     * Проверяет, что после выхода из системы пользователь считается неавторизованным.
     */
    @Test
    void logoutTest() {
        String username = "admin";
        String password = "admin123";
        User user = new User(1L, username, password, "ADMIN");
        when(userRepository.findByUsername(username)).thenReturn(Optional.of(user));
        userService.login(username, password);

        userService.logout();

        assertSoftly(softly -> {
            softly.assertThat(userService.isLoggedIn())
                    .as("После выхода пользователь не должен быть авторизован")
                    .isFalse();

            softly.assertThat(userService.getCurrentUsername())
                    .as("Имя текущего пользователя должно быть null после выхода")
                    .isNull();

            softly.assertThat(userService.getActiveUsersCount())
                    .as("Счётчик активных пользователей должен быть сброшен до 0")
                    .isEqualTo(0);
        });
    }

    /**
     * Проверяет, что обычный пользователь не имеет прав администратора.
     */
    @Test
    void userAccessLevelTest() {
        String username = "user";
        String password = "user123";
        User user = new User(2L, username, password, "USER");
        when(userRepository.findByUsername(username)).thenReturn(Optional.of(user));
        userService.login(username, password);

        assertSoftly(softly -> {
            softly.assertThat(userService.isAdmin())
                    .as("Обычный пользователь не должен иметь прав администратора")
                    .isFalse();

            softly.assertThat(userService.getActiveUsersCount())
                    .as("После входа обычного пользователя счётчик активных должен быть 1")
                    .isEqualTo(1);
        });
    }

    /**
     * Проверяет, что вход с пустым или null именем пользователя вызывает исключение.
     */
    @Test
    void loginWithEmptyOrNullUsernameTest() {
        assertThatThrownBy(() -> userService.login("", "pass"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Имя пользователя не может быть пустым или null");

        assertThatThrownBy(() -> userService.login(null, "pass"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Имя пользователя не может быть пустым или null");
    }

    /**
     * Проверяет, что вход с пустым или null паролем вызывает исключение.
     */
    @Test
    void loginWithEmptyOrNullPasswordTest() {
        assertThatThrownBy(() -> userService.login("user", ""))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Пароль не может быть пустым или null");

        assertThatThrownBy(() -> userService.login("user", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Пароль не может быть пустым или null");
    }

    /**
     * Проверяет, что вход несуществующего пользователя завершается неуспешно.
     */
    @Test
    void loginWithNonExistentUserTest() {
        when(userRepository.findByUsername("unknownUser")).thenReturn(Optional.empty());

        boolean result = userService.login("unknownUser", "pass");

        assertSoftly(softly -> {
            softly.assertThat(result)
                    .as("Вход несуществующего пользователя должен завершиться неуспешно")
                    .isFalse();

            softly.assertThat(userService.getActiveUsersCount())
                    .as("Счётчик активных пользователей не должен увеличиться")
                    .isEqualTo(0);
        });
    }

    /**
     * Проверяет, что вход неактивного пользователя завершается неуспешно.
     */
    @Test
    void loginWithInactiveUserTest() {
        User user = new User(1L, "user", "pass", "USER");
        user.setActive(false);
        when(userRepository.findByUsername("user")).thenReturn(Optional.of(user));

        boolean result = userService.login("user", "pass");

        assertSoftly(softly -> {
            softly.assertThat(result)
                    .as("Вход неактивного пользователя должен завершиться неуспешно")
                    .isFalse();

            softly.assertThat(userService.getActiveUsersCount())
                    .as("Счётчик активных пользователей не должен увеличиться")
                    .isEqualTo(0);
        });
    }

    /**
     * Проверяет, что метод getTotalUsers возвращает корректное количество пользователей.
     */
    @Test
    void getTotalUsersTest() {
        int totalUsers = userService.getTotalUsers();
        assertThat(totalUsers).isEqualTo(2);
    }

    /**
     * Проверяет, что счётчик активных пользователей корректно обновляется.
     */
    @Test
    void multipleLoginsAndLogoutsTest() {
        User admin = new User(1L, "admin", "pass", "ADMIN");
        User user = new User(2L, "user", "pass", "USER");
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(userRepository.findByUsername("user")).thenReturn(Optional.of(user));

        userService.login("admin", "pass");
        assertThat(userService.getActiveUsersCount()).isEqualTo(1);

        userService.login("user", "pass");
        assertThat(userService.getActiveUsersCount()).isEqualTo(2);

        userService.logout();
        assertThat(userService.getActiveUsersCount()).isEqualTo(1);
    }
}