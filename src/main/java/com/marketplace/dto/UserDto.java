package com.marketplace.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * DTO для передачи информации о пользователе. Используется в ответах и, при необходимости, в запросах на управление
 * пользователями.
 */
public class UserDto {

    private Long id;

    @NotBlank(message = "Имя пользователя не может быть пустым")
    private String username;

    private String role;

    private boolean active;

    /**
     * Конструктор по умолчанию, необходимый для Jackson.
     */
    public UserDto() {
    }

    /**
     * Основной конструктор для создания DTO с полными данными.
     *
     * @param id       идентификатор пользователя
     * @param username имя пользователя
     * @param role     роль пользователя
     * @param active   флаг активности
     */
    public UserDto(Long id, String username, String role, boolean active) {
        this.id = id;
        this.username = username;
        this.role = role;
        this.active = active;
    }

    /**
     * Возвращает идентификатор пользователя.
     *
     * @return идентификатор пользователя
     */
    public Long getId() {
        return id;
    }

    /**
     * Устанавливает идентификатор пользователя.
     *
     * @param id идентификатор пользователя
     */
    public void setId(Long id) {
        this.id = id;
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
     * Возвращает роль пользователя.
     *
     * @return роль пользователя
     */
    public String getRole() {
        return role;
    }

    /**
     * Устанавливает роль пользователя.
     *
     * @param role роль пользователя
     */
    public void setRole(String role) {
        this.role = role;
    }

    /**
     * Возвращает флаг активности пользователя.
     *
     * @return true, если пользователь активен
     */
    public boolean isActive() {
        return active;
    }

    /**
     * Устанавливает флаг активности пользователя.
     *
     * @param active флаг активности
     */
    public void setActive(boolean active) {
        this.active = active;
    }
}