package com.marketplace.adapter.out;

import com.marketplace.application.port.out.ProductRepository;
import com.marketplace.config.DatabaseConfig;
import com.marketplace.domain.model.Product;
import com.marketplace.domain.model.Category;
import com.marketplace.exceptions.DataAccessException;
import com.marketplace.exceptions.EntityNotFoundException;
import com.marketplace.repository.rowmappers.ProductRowMapper;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

import static com.marketplace.constants.DbSchemaConstants.*;

/**
 * JDBC-реализация репозитория для управления товарами.
 * Выполняет операции CRUD и поиск/фильтрацию товаров в таблице entity.products.
 * Подключение к БД через защищённый метод getConnection(), что позволяет
 * переопределять его в интеграционных тестах для работы с Testcontainers.
 */
public class JdbcProductRepository implements ProductRepository {

    private final ProductRowMapper rowMapper;

    /**
     * Создаёт репозиторий товаров с указанным маппером для преобразования строк ResultSet в объекты {@link Product}.
     *
     * @param rowMapper маппер для преобразования данных из ResultSet в доменные объекты
     */
    public JdbcProductRepository(ProductRowMapper rowMapper) {
        this.rowMapper = rowMapper;
    }

    /**
     * Сохраняет товар в базу данных.
     *
     * @param product товар для сохранения
     * @return сохранённый товар с присвоенным ID
     * @throws DataAccessException ошибка при взаимодействии с базой данных
     */
    @Override
    public Product save(Product product) {
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                Product saved = (product.getId() == null) ? insert(conn, product) : update(conn, product);
                conn.commit();
                return saved;
            } catch (SQLException e) {
                conn.rollback();
                throw new DataAccessException("Ошибка сохранения товара", e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка подключения к БД", e);
        }
    }

    /**
     * Вставляет новую запись о товаре в базу данных. Возвращает товар с присвоенным идентификатором.
     *
     * @param conn    активное соединение с БД
     * @param product товар для вставки
     * @return сохранённый товар с присвоенным ID
     * @throws SQLException ошибка при выполнении SQL-запроса
     */
    private Product insert(Connection conn, Product product) throws SQLException {
        Timestamp now = Timestamp.valueOf(LocalDateTime.now());
        try (PreparedStatement stmt = conn.prepareStatement(PRODUCT_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            setProductParameters(stmt, product);
            stmt.setTimestamp(7, now);
            stmt.setTimestamp(8, now);

            if (stmt.executeUpdate() == 0) {
                throw new SQLException("Не удалось вставить товар");
            }

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    return product.withId(keys.getLong(1));
                } else {
                    throw new SQLException("ID не сгенерирован");
                }
            }
        }
    }

    /**
     * Обновляет существующую запись о товаре в базе данных.
     *
     * @param conn    активное соединение с БД
     * @param product товар с обновлённой информацией и существующим ID
     * @return обновлённый товар
     * @throws SQLException            ошибка при выполнении SQL-запроса
     * @throws EntityNotFoundException ошибка если товар не найден
     */
    private Product update(Connection conn, Product product) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(PRODUCT_UPDATE)) {
            setProductParameters(stmt, product);
            stmt.setTimestamp(7, Timestamp.valueOf(LocalDateTime.now()));
            stmt.setLong(8, product.getId());

            if (stmt.executeUpdate() == 0) {
                throw new EntityNotFoundException("Товар не найден для обновления");
            }
            return product;
        }
    }

    /**
     * Находит товар по его идентификатору.
     *
     * @param id идентификатор товара
     * @return Optional с товаром, если он найден, иначе пустой
     * @throws DataAccessException ошибка при выполнении запроса
     */
    @Override
    public Optional<Product> findById(Long id) {
        return executeForObject(PRODUCT_FIND_BY_ID, id);
    }

    /**
     * Получает все товары из базы данных. Результат сортируется по идентификатору в порядке возрастания.
     *
     * @return список всех товаров
     * @throws DataAccessException ошибка при выполнении запроса
     */
    @Override
    public List<Product> findAll() {
        return executeQuery(PRODUCT_FIND_ALL);
    }

    /**
     * Находит товары, название которых содержит указанную строку (регистронезависимо).
     *
     * @param name строка для поиска в названии товара
     * @return список товаров, название которых содержит указанную подстроку
     * @throws DataAccessException ошибка при выполнении запроса
     */
    @Override
    public List<Product> findByName(String name) {
        return executeQuery(PRODUCT_FIND_BY_NAME, "%" + name + "%");
    }

    /**
     * Находит товары указанного бренда (регистронезависимо).
     *
     * @param brand название бренда
     * @return список товаров указанного бренда
     * @throws DataAccessException ошибка при выполнении запроса
     */
    @Override
    public List<Product> findByBrand(String brand) {
        return executeQuery(PRODUCT_FIND_BY_BRAND, "%" + brand + "%");
    }

    /**
     * Находит товары, относящиеся к указанной категории.
     *
     * @param category категория для фильтрации
     * @return список товаров в указанной категории и пустой список, если категория null или без ID
     * @throws DataAccessException ошибка при выполнении запроса
     */
    @Override
    public List<Product> findByCategory(Category category) {
        if (category == null || category.getId() == null) return new ArrayList<>();
        return executeQuery(PRODUCT_FIND_BY_CATEGORY, category.getId());
    }

    /**
     * Находит товары в заданном ценовом диапазоне.
     *
     * @param min минимальная цена
     * @param max максимальная цена
     * @return список товаров с ценой в диапазоне [min, max]
     * @throws DataAccessException ошибка при выполнении запроса
     */
    @Override
    public List<Product> findByPriceRange(BigDecimal min, BigDecimal max) {
        return executeQuery(PRODUCT_FIND_BY_PRICE_RANGE, min, max);
    }

    /**
     * Выполняет поиск товаров по ключевому слову
     * в названии, описании, бренде и названии категории (регистронезависимо).
     *
     * @param keyword ключевое слово для поиска
     * @return список товаров, соответствующих запросу
     * @throws DataAccessException ошибка при выполнении запроса
     */
    @Override
    public List<Product> searchByKeyword(String keyword) {
        String pattern = "%" + keyword.toLowerCase() + "%";
        return executeQuery(PRODUCT_SEARCH_BY_KEYWORD, pattern, pattern, pattern, pattern);
    }

    /**
     * Удаляет товар по его идентификатору.
     *
     * @param id идентификатор товара для удаления
     * @return true, если товар был успешно удалён и false, если товар не найден
     * @throws IllegalArgumentException если ID равен null
     * @throws DataAccessException      ошибка при выполнении запроса
     */
    @Override
    public boolean deleteById(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("ID товара не может быть null");
        }
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(PRODUCT_DELETE)) {
            stmt.setLong(1, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка удаления товара", e);
        }
    }

    /**
     * Возвращает общее количество товаров в каталоге.
     *
     * @return количество записей в таблице entity.products
     * @throws DataAccessException ошибка при выполнении запроса
     */
    @Override
    public long count() {
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(PRODUCT_COUNT);
             ResultSet rs = stmt.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка подсчёта товаров", e);
        }
    }

    /**
     * Устанавливает параметры PreparedStatement для операций вставки или обновления товара.
     *
     * @param stmt    PreparedStatement
     * @param product товар, данные которого нужно установить
     * @throws SQLException ошибка при установке параметров
     */
    private void setProductParameters(PreparedStatement stmt, Product product) throws SQLException {
        stmt.setString(1, product.getName());
        stmt.setString(2, product.getDescription());
        stmt.setBigDecimal(3, product.getPrice());
        stmt.setString(4, product.getBrand());
        stmt.setLong(5, product.getCategory().getId());
        stmt.setInt(6, product.getStockQuantity());
    }

    /**
     * Вспомогательный метод для выполнения SQL-запросов, возвращающих список товаров.
     *
     * @param sql    SQL-запрос
     * @param params параметры запроса
     * @return список объектов {@link Product}
     * @throws DataAccessException ошибка при выполнении запроса
     */
    private List<Product> executeQuery(String sql, Object... params) {
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                stmt.setObject(i + 1, params[i]);
            }
            ResultSet rs = stmt.executeQuery();
            return mapToList(rs, rowMapper);
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка выполнения запроса", e);
        }
    }

    /**
     * Вспомогательный метод для выполнения SQL-запросов, возвращающих один товар.
     *
     * @param sql   SQL-запрос
     * @param param параметр запроса
     * @return Optional с товаром, если найден, иначе пустой
     * @throws DataAccessException ошибка при выполнении запроса
     */
    private Optional<Product> executeForObject(String sql, Object param) {
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setObject(1, param);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return Optional.of(rowMapper.mapRow(rs, 1));
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка выполнения запроса", e);
        }
    }

    /**
     * Преобразует {@link ResultSet} в список объектов {@link Product}.
     *
     * @param rs     результат выполнения SQL-запроса
     * @param mapper маппер для преобразования строки в объект
     * @return список объектов {@link Product}
     * @throws SQLException ошибка при чтении данных из ResultSet
     */
    private List<Product> mapToList(ResultSet rs, ProductRowMapper mapper) throws SQLException {
        List<Product> list = new ArrayList<>();
        int rowNum = 0;
        while (rs.next()) {
            list.add(mapper.mapRow(rs, ++rowNum));
        }
        return list;
    }

    /**
     * Получает подключение к БД. Переопределяется в интеграционных тестах.
     *
     * @return активное соединение с базой данных
     * @throws SQLException ошибка при создании подключения
     */
    protected Connection getConnection() throws SQLException {
        return new DatabaseConfig().getConnection();
    }
}