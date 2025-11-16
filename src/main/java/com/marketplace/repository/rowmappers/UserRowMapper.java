package com.marketplace.repository.rowmappers;

import com.marketplace.domain.model.User;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Утилита для маппинга {@link User} из {@link ResultSet}.
 */
public class UserRowMapper {
    public static final UserRowMapper INSTANCE = new UserRowMapper();

    /**
     * Возможен единственный экземпляр класса.
     */
    private UserRowMapper() {
    }

    /**
     * Преобразует текущую строку {@link ResultSet} в объект {@link User}.
     *
     * @param rs     результат выполнения SQL-запроса
     * @param rowNum номер строки (для совместимости)
     * @return объект {@link User} с данными из ResultSet
     * @throws SQLException ошибка при чтении данных
     */
    public User mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new User(
                rs.getLong("id"),
                rs.getString("username"),
                rs.getString("password"),
                rs.getString("role"),
                rs.getBoolean("is_active")
        );
    }
}