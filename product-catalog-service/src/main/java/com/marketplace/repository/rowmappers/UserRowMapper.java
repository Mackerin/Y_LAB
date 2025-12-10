package com.marketplace.repository.rowmappers;

import com.marketplace.domain.model.User;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Утилита для маппинга {@link User} из {@link ResultSet}.
 */
@Component
public class UserRowMapper implements RowMapper<User> {

    /**
     * Публичный конструктор для Spring DI.
     */
    public UserRowMapper() {
    }

    /**
     * Преобразует текущую строку {@link ResultSet} в объект {@link User}.
     *
     * @param rs     результат выполнения SQL-запроса
     * @param rowNum номер строки (для совместимости)
     * @return объект {@link User} с данными из ResultSet
     * @throws SQLException ошибка при чтении данных
     */
    @Override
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