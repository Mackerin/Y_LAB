package com.marketplace.repository.rowmappers;

import com.marketplace.domain.model.Product;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

/**
 * Утилита для маппинга {@link Product} из {@link ResultSet}.
 * Использует {@link CategoryRowMapper} для вложенного маппинга.
 */
@Component
public class ProductRowMapper implements RowMapper<Product> {

    private final CategoryRowMapper categoryRowMapper;

    /**
     * Публичный конструктор для Spring DI.
     *
     * @param categoryRowMapper маппер для категории, внедряемый Spring'ом
     */
    public ProductRowMapper(CategoryRowMapper categoryRowMapper) {
        this.categoryRowMapper = categoryRowMapper;
    }

    /**
     * Преобразует текущую строку {@link ResultSet} в объект {@link Product}.
     *
     * @param rs     результат выполнения SQL-запроса
     * @param rowNum номер строки
     * @return объект {@link Product} с вложенной категорией
     * @throws SQLException ошибка при чтении данных
     */
    @Override
    public Product mapRow(ResultSet rs, int rowNum) throws SQLException {
        Product product = new Product();
        product.setId(rs.getLong("product_id"));
        product.setName(rs.getString("product_name"));
        product.setDescription(rs.getString("product_description"));
        product.setPrice(rs.getBigDecimal("product_price"));
        product.setBrand(rs.getString("product_brand"));
        product.setStockQuantity(rs.getInt("product_stock_quantity"));

        product.setCategory(categoryRowMapper.mapRow(rs, rowNum));

        Timestamp createdAt = rs.getTimestamp("product_created_at");
        if (createdAt != null) {
            product.setCreatedAt(createdAt.toLocalDateTime());
        }

        Timestamp updatedAt = rs.getTimestamp("product_updated_at");
        if (updatedAt != null) {
            product.setUpdatedAt(updatedAt.toLocalDateTime());
        }

        return product;
    }
}