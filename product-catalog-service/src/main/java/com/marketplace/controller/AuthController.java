package com.marketplace.controller;

import com.marketplace.domain.model.User;
import com.marketplace.service.UserService;
import com.marketplace.dto.LoginRequestDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Контроллер для управления аутентификацией пользователей. Обеспечивает вход и выход из системы.
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Аутентификация", description = "Работа с текущей сессией (вход/выход)")
public class AuthController {

    private final UserService userService;

    /**
     * Конструктор контроллера аутентификации с внедрением сервиса пользователей.
     *
     * @param userService сервис для выполнения операций входа/выхода и проверки статуса сессии
     */
    @Autowired
    public AuthController(UserService userService) {
        this.userService = userService;
    }

    /**
     * Обрабатывает запрос на вход в систему. Выполняет валидацию учётных данных через сервис. При успехе генерирует
     * временный токен и возвращает информацию о пользователе. При неудаче возвращает статус 401 Unauthorized.
     *
     * @param loginDto объект с логином и паролем (не может быть null)
     * @return ответ с токеном, ролью и именем пользователя или ошибкой аутентификации
     */
    @PostMapping("/login")
    @Operation(
            summary = "Аутентификация пользователя",
            description = "Выполняет вход в систему по логину и паролю. Возвращает токен и информацию о пользователе."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Успешный вход в систему"),
            @ApiResponse(responseCode = "400", description = "Некорректные данные запроса (пустой логин/пароль)"),
            @ApiResponse(responseCode = "401", description = "Неверные учётные данные"),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера")
    })
    public ResponseEntity<?> login(
            @Parameter(description = "Логин и пароль", required = true)
            @Valid
            @RequestBody LoginRequestDto loginDto) {

        boolean success = userService.login(loginDto.getUsername(), loginDto.getPassword());
        if (!success) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Неверное имя пользователя или пароль"));
        }
        User user = userService.getCurrentUser();
        String token = userService.generateToken(user.getUsername());
        return ResponseEntity.ok(createLoginResponse(user, token));
    }

    /**
     * Обрабатывает запрос на выход из системы. Проверяет наличие активной сессии через сервис. При отсутствии сессии
     * возвращает 401 Unauthorized. При успехе очищает сессию и возвращает подтверждение.
     *
     * @return подтверждение выхода или ошибка, если пользователь не был залогинен
     */
    @PostMapping("/logout")
    @Operation(
            summary = "Завершение сессии пользователя",
            description = "Выполняет выход из системы. Требует активной аутентифицированной сессии."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Выход выполнен успешно"),
            @ApiResponse(responseCode = "401", description = "Пользователь не аутентифицирован"),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера")
    })
    public ResponseEntity<?> logout() {
        if (!userService.isLoggedIn()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Пользователь не аутентифицирован"));
        }

        User user = userService.getCurrentUser();
        userService.logout();

        return ResponseEntity.ok(createLogoutResponse(user));
    }

    /**
     * Создает ответ для успешного входа в систему
     */
    private Map<String, Object> createLoginResponse(User user, String token) {
        return Map.of(
                "message", "Успешный вход",
                "username", user.getUsername(),
                "role", user.getRole(),
                "token", token
        );
    }

    /**
     * Создает ответ для выхода из системы
     */
    private Map<String, Object> createLogoutResponse(User user) {
        return Map.of(
                "message", "Выход выполнен успешно",
                "username", user.getUsername()
        );
    }
}