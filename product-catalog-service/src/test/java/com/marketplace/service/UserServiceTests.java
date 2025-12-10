package com.marketplace.service;

import com.marketplace.application.port.out.UserRepository;
import com.marketplace.domain.model.User;
import com.marketplace.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.SoftAssertions.assertSoftly;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Тесты для UserService")
class UserServiceTests {

    @Mock
    private UserRepository userRepository;
    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository);
    }

    @Test
    @DisplayName("Вход в систему с корректными учётными данными проходит успешно")
    void validCredentialsTest() {
        User user = createAdminUser();
        when(userRepository.findByUsername(user.getUsername())).thenReturn(Optional.of(user));

        boolean result = userService.login(user.getUsername(), user.getPassword());

        assertSoftly(softly -> {
            softly.assertThat(result).isTrue();
            softly.assertThat(userService.isLoggedIn()).isTrue();
            softly.assertThat(userService.isAdmin()).isTrue();
            softly.assertThat(userService.getActiveUsersCount()).isEqualTo(1);
        });
    }

    @Test
    @DisplayName("Вход с неверным паролем завершается неуспешно")
    void invalidPasswordTest() {
        User user = createAdminUser();
        when(userRepository.findByUsername(user.getUsername())).thenReturn(Optional.of(user));

        boolean result = userService.login(user.getUsername(), "wrongPass");

        assertSoftly(softly -> {
            softly.assertThat(result).isFalse();
            softly.assertThat(userService.isLoggedIn()).isFalse();
            softly.assertThat(userService.getActiveUsersCount()).isEqualTo(0);
        });
    }

    @Test
    @DisplayName("После выхода из системы пользователь становится неавторизованным")
    void logoutTest() {
        User user = createAdminUser();
        when(userRepository.findByUsername(user.getUsername())).thenReturn(Optional.of(user));
        userService.login(user.getUsername(), user.getPassword());

        userService.logout();

        assertSoftly(softly -> {
            softly.assertThat(userService.isLoggedIn()).isFalse();
            softly.assertThat(userService.getCurrentUsername()).isNull();
            softly.assertThat(userService.getActiveUsersCount()).isEqualTo(0);
        });
    }

    @Test
    @DisplayName("Обычный пользователь не имеет прав администратора")
    void userAccessLevelTest() {
        User user = createRegularUser();
        when(userRepository.findByUsername(user.getUsername())).thenReturn(Optional.of(user));
        userService.login(user.getUsername(), user.getPassword());

        assertSoftly(softly -> {
            softly.assertThat(userService.isAdmin()).isFalse();
            softly.assertThat(userService.getActiveUsersCount()).isEqualTo(1);
        });
    }

    @Test
    @DisplayName("Вход с пустым или null именем пользователя вызывает исключение")
    void loginWithEmptyOrNullUsernameTest() {
        assertThatThrownBy(() -> userService.login("", "pass"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Имя пользователя не может быть пустым или null");

        assertThatThrownBy(() -> userService.login(null, "pass"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Имя пользователя не может быть пустым или null");
    }

    @Test
    @DisplayName("Вход с пустым или null паролем вызывает исключение")
    void loginWithEmptyOrNullPasswordTest() {
        assertThatThrownBy(() -> userService.login("user", ""))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Пароль не может быть пустым или null");

        assertThatThrownBy(() -> userService.login("user", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Пароль не может быть пустым или null");
    }

    @Test
    @DisplayName("Вход несуществующего пользователя завершается неуспешно")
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

    @Test
    @DisplayName("Вход неактивного пользователя завершается неуспешно")
    void loginWithInactiveUserTest() {
        User user = createInactiveUser();
        when(userRepository.findByUsername(user.getUsername())).thenReturn(Optional.of(user));

        boolean result = userService.login(user.getUsername(), user.getPassword());

        assertSoftly(softly -> {
            softly.assertThat(result).isFalse();
            softly.assertThat(userService.getActiveUsersCount()).isEqualTo(0);
        });
    }

    @Test
    @DisplayName("Метод getTotalUsers возвращает корректное количество пользователей из репозитория")
    void getTotalUsersTest() {
        when(userRepository.count()).thenReturn(5L);
        int totalUsers = userService.getTotalUsers();
        assertThat(totalUsers).isEqualTo(5);
    }

    @Test
    @DisplayName("Счётчик активных пользователей корректно обновляется при нескольких входах и выходах")
    void multipleLoginsAndLogoutsTest() {
        User admin = createAdminUser();
        User user = createRegularUser();
        when(userRepository.findByUsername(admin.getUsername())).thenReturn(Optional.of(admin));
        when(userRepository.findByUsername(user.getUsername())).thenReturn(Optional.of(user));

        userService.login(admin.getUsername(), admin.getPassword());
        assertThat(userService.getActiveUsersCount()).isEqualTo(1);

        userService.login(user.getUsername(), user.getPassword());
        assertThat(userService.getActiveUsersCount()).isEqualTo(2);

        userService.logout();
        assertThat(userService.getActiveUsersCount()).isEqualTo(1);
    }

    private User createAdminUser() {
        return new User(1L, "admin", "admin123", "ADMIN",
                true);
    }

    private User createRegularUser() {
        return new User(2L, "user", "userPass", "USER",
                true);
    }

    private User createInactiveUser() {
        return new User(3L, "inactive", "pass", "USER",
                false);
    }
}