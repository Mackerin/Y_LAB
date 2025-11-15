package com.marketplace.repository.rowmappers;

import com.marketplace.domain.model.Category;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Утилита для маппинга {@link Category} из {@link ResultSet}.
 */
public class CategoryRowMapper {

    public static final CategoryRowMapper INSTANCE = new CategoryRowMapper();

    /**
     * Возможен единственный экземпляр класса.
     */
    private CategoryRowMapper() {
    }

    /**
     * Преобразует текущую строку {@link ResultSet} в объект {@link Category}.
     *
     * @param rs     результат выполнения SQL-запроса
     * @param rowNum номер строки (для совместимости)
     * @return объект {@link Category} с данными из ResultSet
     * @throws SQLException ошибка при чтении данных
     */
    public Category mapRow(ResultSet rs, int rowNum) throws SQLException {
        Category category = new Category();
        category.setId(rs.getLong("category_id"));
        category.setName(rs.getString("category_name"));
        category.setDescription(rs.getString("category_description"));
        return category;
    }
}