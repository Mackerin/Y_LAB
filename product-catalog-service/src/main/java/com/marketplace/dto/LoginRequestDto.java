package com.marketplace.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import jakarta.validation.constraints.NotBlank;

/**
 * DTO для передачи учётных данных при входе пользователя в систему. Используется в запросе к эндпоинту аутентификации.
 */
@Schema(description = "Запрос на аутентификацию пользователя")
public class LoginRequestDto {

    @Schema(description = "Имя пользователя", example = "admin", required = true)
    @NotBlank(message = "Имя пользователя не может быть пустым")
    private String username;

    @Schema(description = "Пароль", example = "adminPass", required = true)
    @NotBlank(message = "Пароль не может быть пустым")
    private String password;

    /**
     * Пустой конструктор, необходимый для десериализации Jackson.
     */
    public LoginRequestDto() {
    }

    /**
     * Возвращает имя пользователя.
     *
     * @return имя пользователя
     */
    public String getUsername() {
        return username;
    }

    /**
     * Устанавливает имя пользователя.
     *
     * @param username имя пользователя
     */
    public void setUsername(String username) {
        this.username = username;
    }

    /**
     * Возвращает пароль пользователя.
     *
     * @return пароль пользователя
     */
    public String getPassword() {
        return password;
    }

    /**
     * Устанавливает пароль пользователя.
     *
     * @param password пароль пользователя
     */
    public void setPassword(String password) {
        this.password = password;
    }
}