package com.marketplace.adapter.out;

import com.marketplace.application.port.out.ProductRepository;
import com.marketplace.domain.model.Category;
import com.marketplace.domain.model.Product;
import com.marketplace.exceptions.DataAccessException;
import com.marketplace.exceptions.EntityNotFoundException;
import com.marketplace.repository.rowmappers.ProductRowMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static com.marketplace.constants.DbSchemaConstants.*;

/**
 * Реализация репозитория товаров на основе JDBC. Обеспечивает CRUD-операции над товарами в базе данных. Использует
 * {@link JdbcTemplate} для безопасного выполнения SQL-запросов и предотвращения SQL-инъекций.
 */
@Repository
@Transactional
public class JdbcProductRepository implements ProductRepository {

    private final JdbcTemplate jdbcTemplate;
    private final ProductRowMapper rowMapper;

    /**
     * Конструктор репозитория товаров с внедрением зависимостей через Spring.
     *
     * @param jdbcTemplate экземпляр {@link JdbcTemplate} для выполнения SQL-операций
     * @param rowMapper    маппер для преобразования строк результата SQL-запроса в объекты {@link Product}
     */
    @Autowired
    public JdbcProductRepository(JdbcTemplate jdbcTemplate, ProductRowMapper rowMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.rowMapper = rowMapper;
    }

    /**
     * Сохраняет товар в базу данных. Если у товара нет ID - выполняет вставку, если ID есть - обновляет существующую
     * запись.
     *
     * @param product товар для сохранения (может быть новым или существующим)
     * @return сохранённый товар с присвоенным ID (если был новый)
     * @throws DataAccessException если произошла ошибка при взаимодействии с БД
     */
    @Override
    public Product save(Product product) {
        if (product.getId() == null) {
            return insert(product);
        } else {
            return update(product);
        }
    }

    /**
     * Вставляет новый товар в таблицу. Устанавливает поля createdAt и updatedAt.
     *
     * @param product товар без ID (обязательно)
     * @return сохранённый товар с присвоенным ID
     * @throws DataAccessException если произошла ошибка при выполнении запроса
     */
    private Product insert(Product product) {
        try {
            KeyHolder keyHolder = new GeneratedKeyHolder();
            Timestamp now = Timestamp.valueOf(LocalDateTime.now());

            jdbcTemplate.update(connection -> {
                try {
                    PreparedStatement ps = connection.prepareStatement(PRODUCT_INSERT, new String[]{"id"});
                    setProductParameters(ps, product);
                    ps.setTimestamp(7, now);
                    ps.setTimestamp(8, now);
                    return ps;
                } catch (SQLException e) {
                    throw new DataAccessException("Ошибка подготовки SQL запроса", e);
                }
            }, keyHolder);

            Number key = keyHolder.getKey();
            if (key != null) {
                return product.withId(key.longValue());
            }
            throw new DataAccessException("Не удалось получить ID товара");

        } catch (Exception e) {
            throw new DataAccessException("Ошибка вставки товара", e);
        }
    }

    /**
     * Обновляет существующий товар по его ID. Устанавливает поле updatedAt. Выбрасывает {@link EntityNotFoundException},
     * если товар не найден.
     *
     * @param product товар с установленным ID
     * @return обновлённый товар
     * @throws EntityNotFoundException если товар с таким ID не существует
     * @throws DataAccessException     если произошла ошибка при выполнении запроса
     */
    private Product update(Product product) {
        try {
            Timestamp now = Timestamp.valueOf(LocalDateTime.now());
            int updated = jdbcTemplate.update(PRODUCT_UPDATE,
                    product.getName(),
                    product.getDescription(),
                    product.getPrice(),
                    product.getBrand(),
                    product.getCategory().getId(),
                    product.getStockQuantity(),
                    now,
                    product.getId()
            );

            if (updated == 0) {
                throw new EntityNotFoundException("Товар не найден для обновления");
            }
            return product;

        } catch (EntityNotFoundException e) {
            throw e;
        } catch (Exception e) {
            throw new DataAccessException("Ошибка обновления товара", e);
        }
    }

    /**
     * Находит товар по его идентификатору.
     *
     * @param id идентификатор товара
     * @return {@link Optional} с товаром, если он найден или пустой, если нет
     * @throws DataAccessException если произошла ошибка при выполнении запроса
     */
    @Override
    public Optional<Product> findById(Long id) {
        try {
            List<Product> products = jdbcTemplate.query(PRODUCT_FIND_BY_ID, rowMapper, id);
            return products.isEmpty() ? Optional.empty() : Optional.of(products.get(0));
        } catch (Exception e) {
            throw new DataAccessException("Ошибка поиска товара по ID", e);
        }
    }

    /**
     * Возвращает все товары из базы данных.
     *
     * @return список всех товаров и пустой, если таблица пуста
     * @throws DataAccessException если произошла ошибка при выполнении запроса
     */
    @Override
    public List<Product> findAll() {
        try {
            return jdbcTemplate.query(PRODUCT_FIND_ALL, rowMapper);
        } catch (Exception e) {
            throw new DataAccessException("Ошибка загрузки всех товаров", e);
        }
    }

    /**
     * Находит товары по названию.
     *
     * @param name часть названия товара
     * @return список товаров, содержащих указанную подстроку в названии
     * @throws DataAccessException если произошла ошибка при выполнении запроса
     */
    @Override
    public List<Product> findByName(String name) {
        try {
            return jdbcTemplate.query(PRODUCT_FIND_BY_NAME, rowMapper, "%" + name + "%");
        } catch (Exception e) {
            throw new DataAccessException("Ошибка поиска товаров по имени", e);
        }
    }

    /**
     * Находит товары по бренду.
     *
     * @param brand часть названия бренда
     * @return список товаров указанного бренда
     * @throws DataAccessException если произошла ошибка при выполнении запроса
     */
    @Override
    public List<Product> findByBrand(String brand) {
        try {
            return jdbcTemplate.query(PRODUCT_FIND_BY_BRAND, rowMapper, "%" + brand + "%");
        } catch (Exception e) {
            throw new DataAccessException("Ошибка поиска товаров по бренду", e);
        }
    }

    /**
     * Находит товары по категории.
     *
     * @param category объект категории
     * @return список товаров указанной категории
     * @throws DataAccessException если произошла ошибка при выполнении запроса
     */
    @Override
    public List<Product> findByCategory(Category category) {
        if (category == null || category.getId() == null) {
            return List.of();
        }
        return findByCategoryId(category.getId());
    }

    /**
     * Находит товары по идентификатору категории.
     *
     * @param categoryId идентификатор категории
     * @return список товаров указанной категории
     * @throws DataAccessException если произошла ошибка при выполнении запроса
     */
    @Override
    public List<Product> findByCategoryId(Long categoryId) {
        if (categoryId == null) {
            return List.of();
        }
        try {
            return jdbcTemplate.query(PRODUCT_FIND_BY_CATEGORY, rowMapper, categoryId);
        } catch (Exception e) {
            throw new DataAccessException("Ошибка поиска товаров по ID категории", e);
        }
    }

    /**
     * Находит товары в заданном ценовом диапазоне.
     *
     * @param min минимальная цена ( >= 0)
     * @param max максимальная цена ( >= min)
     * @return список товаров в указанном диапазоне
     * @throws DataAccessException если произошла ошибка при выполнении запроса
     */
    @Override
    public List<Product> findByPriceRange(BigDecimal min, BigDecimal max) {
        try {
            return jdbcTemplate.query(PRODUCT_FIND_BY_PRICE_RANGE, rowMapper, min, max);
        } catch (Exception e) {
            throw new DataAccessException("Ошибка поиска товаров по ценовому диапазону", e);
        }
    }

    /**
     * Поиск товаров по ключевому слову. Ищет совпадения в названии, описании, бренде и категории.
     *
     * @param keyword ключевое слово
     * @return список товаров, содержащих ключевое слово
     * @throws DataAccessException если произошла ошибка при выполнении запроса
     */
    @Override
    public List<Product> searchByKeyword(String keyword) {
        try {
            String pattern = "%" + keyword.toLowerCase() + "%";
            return jdbcTemplate.query(PRODUCT_SEARCH_BY_KEYWORD, rowMapper, pattern, pattern, pattern, pattern);
        } catch (Exception e) {
            throw new DataAccessException("Ошибка поиска товаров по ключевому слову", e);
        }
    }

    /**
     * Удаляет товар по его идентификатору.
     *
     * @param id идентификатор товара
     * @return true, если товар был удалён и false, если товар не найден
     * @throws IllegalArgumentException если id равен null
     * @throws DataAccessException      если произошла ошибка при выполнении запроса
     */
    @Override
    public boolean deleteById(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("ID товара не может быть null");
        }
        try {
            int deleted = jdbcTemplate.update(PRODUCT_DELETE, id);
            return deleted > 0;
        } catch (Exception e) {
            throw new DataAccessException("Ошибка удаления товара", e);
        }
    }

    /**
     * Возвращает общее количество товаров в базе данных.
     *
     * @return число товаров
     * @throws DataAccessException если произошла ошибка при выполнении запроса
     */
    @Override
    public long count() {
        try {
            Long count = jdbcTemplate.queryForObject(PRODUCT_COUNT, Long.class);
            return count != null ? count : 0L;
        } catch (Exception e) {
            throw new DataAccessException("Ошибка подсчёта товаров", e);
        }
    }

    /**
     * Устанавливает параметры PreparedStatement для вставки товара.
     *
     * @param ps      PreparedStatement, который нужно заполнить
     * @param product товар, данные которого нужно установить
     * @throws SQLException если возникла ошибка SQL
     */
    private void setProductParameters(PreparedStatement ps, Product product) throws SQLException {
        ps.setString(1, product.getName());
        ps.setString(2, product.getDescription());
        ps.setBigDecimal(3, product.getPrice());
        ps.setString(4, product.getBrand());
        ps.setLong(5, product.getCategory().getId());
        ps.setInt(6, product.getStockQuantity());
    }
}