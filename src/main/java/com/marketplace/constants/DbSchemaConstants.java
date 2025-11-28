package com.marketplace.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * Константы SQL-запросов для репозиториев.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class DbSchemaConstants {

    /**
     * Константы запросов для аудита.
     */
    public static final String AUDIT_INSERT = """
            INSERT INTO service.audit_log (user_id, username, action, entity_type, entity_id, timestamp)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

    public static final String AUDIT_FIND_BY_USER_ID = """
            SELECT id, user_id, username, action, entity_type, entity_id, timestamp
            FROM service.audit_log
            WHERE user_id = ?
            ORDER BY timestamp DESC
            """;

    public static final String AUDIT_FIND_BY_USERNAME = """
            SELECT a.id, a.user_id, a.action, a.entity_type, a.entity_id, a.timestamp, u.username
            FROM service.audit_log a
            JOIN entity.users u ON a.user_id = u.id
            WHERE u.username = ?
            ORDER BY a.timestamp DESC
            """;

    public static final String AUDIT_FIND_ALL = """
            SELECT a.id, a.user_id, a.action, a.entity_type, a.entity_id, a.timestamp, u.username
            FROM service.audit_log a
            JOIN entity.users u ON a.user_id = u.id
            ORDER BY a.id ASC
            """;

    /**
     * Константы запросов для товаров.
     */
    public static final String PRODUCT_FIND_BY_ID = """
            SELECT p.id AS product_id, p.name AS product_name, p.description AS product_description,
                   p.price AS product_price, p.brand AS product_brand, p.stock_quantity AS product_stock_quantity,
                   p.created_at AS product_created_at, p.updated_at AS product_updated_at,
                   c.id AS category_id, c.name AS category_name, c.description AS category_description
            FROM entity.products p
            LEFT JOIN entity.categories c ON p.category_id = c.id
            WHERE p.id = ?
            """;

    public static final String PRODUCT_FIND_ALL = """
            SELECT p.id AS product_id, p.name AS product_name, p.description AS product_description,
                   p.price AS product_price, p.brand AS product_brand, p.stock_quantity AS product_stock_quantity,
                   p.created_at AS product_created_at, p.updated_at AS product_updated_at,
                   c.id AS category_id, c.name AS category_name, c.description AS category_description
            FROM entity.products p
            LEFT JOIN entity.categories c ON p.category_id = c.id
            ORDER BY p.id ASC
            """;

    public static final String PRODUCT_FIND_BY_CATEGORY = """
            SELECT p.id AS product_id, p.name AS product_name, p.description AS product_description,
                   p.price AS product_price, p.brand AS product_brand, p.stock_quantity AS product_stock_quantity,
                   p.created_at AS product_created_at, p.updated_at AS product_updated_at,
                   c.id AS category_id, c.name AS category_name, c.description AS category_description
            FROM entity.products p
            LEFT JOIN entity.categories c ON p.category_id = c.id
            WHERE c.id = ?
            ORDER BY p.name
            """;

    public static final String PRODUCT_FIND_BY_BRAND = """
            SELECT p.id AS product_id, p.name AS product_name, p.description AS product_description,
                   p.price AS product_price, p.brand AS product_brand, p.stock_quantity AS product_stock_quantity,
                   p.created_at AS product_created_at, p.updated_at AS product_updated_at,
                   c.id AS category_id, c.name AS category_name, c.description AS category_description
            FROM entity.products p
            LEFT JOIN entity.categories c ON p.category_id = c.id
            WHERE LOWER(p.brand) LIKE LOWER(?)
            ORDER BY p.name
            """;

    public static final String PRODUCT_FIND_BY_NAME = """
            SELECT p.id AS product_id, p.name AS product_name, p.description AS product_description,
                   p.price AS product_price, p.brand AS product_brand, p.stock_quantity AS product_stock_quantity,
                   p.created_at AS product_created_at, p.updated_at AS product_updated_at,
                   c.id AS category_id, c.name AS category_name, c.description AS category_description
            FROM entity.products p
            LEFT JOIN entity.categories c ON p.category_id = c.id
            WHERE LOWER(p.name) LIKE LOWER(?)
            ORDER BY p.name
            """;

    public static final String PRODUCT_FIND_BY_PRICE_RANGE = """
            SELECT p.id AS product_id, p.name AS product_name, p.description AS product_description,
                   p.price AS product_price, p.brand AS product_brand, p.stock_quantity AS product_stock_quantity,
                   p.created_at AS product_created_at, p.updated_at AS product_updated_at,
                   c.id AS category_id, c.name AS category_name, c.description AS category_description
            FROM entity.products p
            LEFT JOIN entity.categories c ON p.category_id = c.id
            WHERE p.price BETWEEN ? AND ?
            ORDER BY p.price
            """;

    public static final String PRODUCT_SEARCH_BY_KEYWORD = """
            SELECT p.id AS product_id, p.name AS product_name, p.description AS product_description,
                   p.price AS product_price, p.brand AS product_brand, p.stock_quantity AS product_stock_quantity,
                   p.created_at AS product_created_at, p.updated_at AS product_updated_at,
                   c.id AS category_id, c.name AS category_name, c.description AS category_description
            FROM entity.products p
            LEFT JOIN entity.categories c ON p.category_id = c.id
            WHERE LOWER(p.name) LIKE LOWER(?)
               OR LOWER(p.description) LIKE LOWER(?)
               OR LOWER(p.brand) LIKE LOWER(?)
               OR LOWER(c.name) LIKE LOWER(?)
            ORDER BY p.name
            """;

    public static final String PRODUCT_COUNT = "SELECT COUNT(*) FROM entity.products";

    public static final String PRODUCT_DELETE = "DELETE FROM entity.products WHERE id = ?";

    public static final String PRODUCT_INSERT = """
            INSERT INTO entity.products (name, description, price, brand, category_id, stock_quantity, created_at, updated_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;

    public static final String PRODUCT_UPDATE = """
            UPDATE entity.products
            SET name = ?, description = ?, price = ?, brand = ?, category_id = ?, stock_quantity = ?, updated_at = ?
            WHERE id = ?
            """;

    /**
     * Константы запросов для пользователей.
     */
    public static final String USER_FIND_BY_ID =
            "SELECT id, username, password, role, is_active FROM entity.users WHERE id = ?";
    public static final String USER_FIND_BY_USERNAME =
            "SELECT id, username, password, role, is_active FROM entity.users WHERE username = ?";
    public static final String USER_FIND_ALL = "SELECT id, username, password, role, is_active FROM entity.users";
    public static final String USER_COUNT = "SELECT COUNT(*) FROM entity.users";
    public static final String USER_INSERT =
            "INSERT INTO entity.users (username, password, role, is_active) VALUES (?, ?, ?, ?)";
    public static final String USER_UPDATE =
            "UPDATE entity.users SET username = ?, password = ?, role = ?, is_active = ? WHERE id = ?";
}