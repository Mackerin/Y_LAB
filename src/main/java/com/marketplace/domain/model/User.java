package com.marketplace.domain.model;

import lombok.*;

/**
 * Доменная сущность, представляющая пользователя системы.
 * Содержит данные для аутентификации и авторизации.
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
     * Конструктор пользователя с указанными параметрами.
     *
     * @param id       идентификатор пользователя
     * @param username имя пользователя для входа
     * @param password пароль для аутентификации
     * @param role     роль пользователя (ADMIN или USER)
     */
    public User(Long id, String username, String password, String role) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.role = role;
        this.isActive = true;
    }
}