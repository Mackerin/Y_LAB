package com.marketplace.repository.rowmappers;

import com.marketplace.domain.model.Category;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Утилита для маппинга {@link Category} из {@link ResultSet}.
 */
@Component
public class CategoryRowMapper implements RowMapper<Category> {

    /**
     * Публичный конструктор для Spring DI.
     */
    public CategoryRowMapper() {
    }

    /**
     * Преобразует текущую строку {@link ResultSet} в объект {@link Category}.
     *
     * @param rs     результат выполнения SQL-запроса
     * @param rowNum номер строки (для совместимости)
     * @return объект {@link Category} с данными из ResultSet
     * @throws SQLException ошибка при чтении данных
     */
    @Override
    public Category mapRow(ResultSet rs, int rowNum) throws SQLException {
        Category category = new Category();
        category.setId(rs.getLong("category_id"));
        category.setName(rs.getString("category_name"));
        category.setDescription(rs.getString("category_description"));
        return category;
    }
}