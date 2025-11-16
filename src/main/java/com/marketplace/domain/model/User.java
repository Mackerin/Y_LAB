package com.marketplace.domain.model;

import lombok.*;

/**
 * Доменная сущность, представляющая пользователя системы. Содержит данные для аутентификации и авторизации.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class User {
    private Long id;
    private String username;
    private String password;
    private String role;
    private boolean isActive = true;

    /**
     * Конструктор пользователя с указанными данными и активным статусом.
     *
     * @param username имя пользователя
     * @param password пароль
     * @param role     роль пользователя
     */
    public User(String username, String password, String role) {
        this.username = username;
        this.password = password;
        this.role = role;
        this.isActive = true;
    }

    /**
     * Создаёт копию пользователя с новым идентификатором.
     *
     * @param newId новый идентификатор
     * @return копия пользователя с указанным ID
     */
    public User withId(Long newId) {
        User user = new User();
        user.setId(newId);
        user.setUsername(this.username);
        user.setPassword(this.password);
        user.setRole(this.role);
        user.setActive(this.isActive);
        return user;
    }
}