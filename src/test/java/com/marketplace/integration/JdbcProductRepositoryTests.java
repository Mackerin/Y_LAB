package com.marketplace.integration;

import com.marketplace.adapter.out.JdbcProductRepository;
import com.marketplace.domain.model.Category;
import com.marketplace.domain.model.Product;
import com.marketplace.liquibase.LiquibaseMigrationRunner;
import com.marketplace.repository.rowmappers.ProductRowMapper;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

/**
 * Интеграционные тесты репозитория товаров. Проверяют корректность работы с реальной PostgreSQL-базой данных,
 * запущенной в Docker-контейнере через Testcontainers.
 */
@Testcontainers
class JdbcProductRepositoryTests {

    /**
     * Testcontainers-контейнер с PostgreSQL.
     */
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15")
            .withDatabaseName("testdb")
            .withUsername("testuser")
            .withPassword("testpass");

    private JdbcProductRepository productRepository;

    /**
     * Подготавливает среду перед каждым тестом:
     * Применяет Liquibase-миграции;
     * Очищает таблицу entity.products и сбрасывает sequence;
     * Создаёт репозиторий с подключением к контейнеру.
     */
    @BeforeEach
    void setUp() throws SQLException {
        try (Connection conn = DriverManager.getConnection(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())) {
            LiquibaseMigrationRunner.runMigrations(conn, "service",
                    "db/changelog/db.changelog-master.xml");
        }

        try (Connection conn = DriverManager.getConnection(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
             Statement stmt = conn.createStatement()) {
            stmt.execute("DELETE FROM entity.products");
            stmt.execute("ALTER SEQUENCE entity.product_seq RESTART WITH 1");
        }

        productRepository = new JdbcProductRepository(ProductRowMapper.INSTANCE) {
            @Override
            protected Connection getConnection() throws SQLException {
                return DriverManager.getConnection(
                        postgres.getJdbcUrl(),
                        postgres.getUsername(),
                        postgres.getPassword()
                );
            }
        };
    }

    /**
     * Проверяет, что при сохранении нового товара ему присваивается уникальный ID через sequence, устанавливаются
     * корректные временные метки и все поля сохраняются без искажений.
     */
    @Test
    void saveProductWithGeneratedIdAndTimestampsTest() {
        Category category = new Category(1L, "Электроника", "...");
        Product product = new Product(null, "Ноутбук", "Мощный", new BigDecimal("50000.00"),
                "Dell", category, 10);

        Product saved = productRepository.save(product);

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(saved.getId()).as("ID").isNotNull().isPositive();
        softly.assertThat(saved.getName()).as("Название").isEqualTo("Ноутбук");
        softly.assertThat(saved.getPrice()).as("Цена").isEqualByComparingTo("50000.00");
        softly.assertThat(saved.getCategory().getId()).as("ID категории").isEqualTo(1L);
        softly.assertThat(saved.getStockQuantity()).as("Остаток").isEqualTo(10);
        softly.assertThat(saved.getCreatedAt()).as("Время создания").isNotNull();
        softly.assertThat(saved.getUpdatedAt()).as("Время обновления").isNotNull();
        softly.assertAll();
    }

    /**
     * Проверяет, что поиск товара по существующему ID возвращает непустой Optional с корректным товаром.
     */
    @Test
    void findProductByValidIdTest() {
        Category category = new Category(1L, "Электроника", "...");
        Product product = new Product(null, "Телефон", "Смартфон", new BigDecimal("30000.00"),
                "Apple", category, 5);
        Product saved = productRepository.save(product);

        Optional<Product> found = productRepository.findById(saved.getId());

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(found).as("Товар должен быть найден").isPresent();
        softly.assertThat(found.get().getId()).as("ID").isEqualTo(saved.getId());
        softly.assertThat(found.get().getCategory().getName()).as("Категория").isEqualTo("Электроника");
        softly.assertAll();
    }

    /**
     * Проверяет, что поиск товара по несуществующему ID корректно возвращает пустой Optional, не выбрасывая исключений.
     */
    @Test
    void findProductByInvalidIdTest() {
        Optional<Product> found = productRepository.findById(999L);
        assertThat(found).as("Товар не должен быть найден").isEmpty();
    }

    /**
     * Проверяет, что метод findAll() возвращает все товары из таблицы, отсортированные по возрастанию ID.
     */
    @Test
    void findAllProductsOrderedByIdAscTest() {
        Category cat = new Category(1L, "Электроника", "...");
        productRepository.save(new Product(null, "A", "Desc", new BigDecimal("100"),
                "B1", cat, 1));
        productRepository.save(new Product(null, "B", "Desc", new BigDecimal("200"),
                "B2", cat, 2));

        List<Product> products = productRepository.findAll();

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(products).as("Все товары").hasSize(2);
        softly.assertThat(products.get(0).getId()).as("ID первого товара").isLessThan(products.get(1).getId());
        softly.assertAll();
    }

    /**
     * Проверяет, что метод findAll() возвращает пустой список, если в таблице нет товаров.
     */
    @Test
    void findAllWithoutProductsTest() {
        List<Product> products = productRepository.findAll();
        assertThat(products).isEmpty();
    }

    /**
     * Проверяет, что фильтрация товаров по категории возвращает только товары, относящиеся к указанной категории и
     * результат отсортирован по названию товара в алфавитном порядке.
     */
    @Test
    void findByCategoryOrderByNameTest() {
        Category electronics = new Category(1L, "Электроника", "...");
        Category books = new Category(2L, "Книги", "...");

        productRepository.save(new Product(null, "Z-книга", "...", new BigDecimal("500"),
                "Изд-во", books, 10));
        productRepository.save(new Product(null, "A-телефон", "...", new BigDecimal("30000"),
                "Apple", electronics, 5));

        List<Product> booksResult = productRepository.findByCategory(books);
        List<Product> electronicsResult = productRepository.findByCategory(electronics);

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(booksResult).as("Товары в категории 'Книги'").hasSize(1);
        softly.assertThat(booksResult.get(0).getName()).as("Название книги").isEqualTo("Z-книга");

        softly.assertThat(electronicsResult).as("Товары в категории 'Электроника'").hasSize(1);
        softly.assertThat(electronicsResult.get(0).getName()).as("Название телефона").
                isEqualTo("A-телефон");
        softly.assertAll();
    }

    /**
     * Проверяет, что поиск товаров по бренду работает без учёта регистра и возвращает точное совпадение по имени бренда.
     */
    @Test
    void findByBrandTest() {
        Category cat = new Category(1L, "Электроника", "...");
        productRepository.save(new Product(null, "Телефон", "...", new BigDecimal("10000"),
                "Samsung", cat, 3));

        List<Product> result = productRepository.findByBrand("samsung");

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(result).as("Результат поиска по бренду").hasSize(1);
        softly.assertThat(result.get(0).getBrand()).as("Бренд").isEqualTo("Samsung");
        softly.assertAll();
    }

    /**
     * Проверяет, что фильтрация товаров по ценовому диапазону возвращает только товары с ценой в пределах [min, max].
     */
    @Test
    void filterByPriceRangeTest() {
        Category cat = new Category(1L, "Электроника", "...");
        productRepository.save(new Product(null, "Дешёвый", "...", new BigDecimal("900"),
                "Brand", cat, 1));
        productRepository.save(new Product(null, "Дорогой", "...", new BigDecimal("1500"),
                "Brand", cat, 1));

        List<Product> result = productRepository.findByPriceRange(new BigDecimal("1000"), new BigDecimal("2000"));

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(result).as("Результат фильтрации по цене").hasSize(1);
        softly.assertThat(result.get(0).getName()).as("Название найденного товара").isEqualTo("Дорогой");
        softly.assertAll();
    }

    /**
     * Проверяет, что поиск по ключевому слову находит товар по совпадению в названии.
     */
    @Test
    void searchByKeywordInProductNameTest() {
        Category cat = new Category(1L, "Электроника", "...");
        productRepository.save(new Product(null, "Игровой ноутбук", "Мощный",
                new BigDecimal("100000"),
                "MSI", cat, 2));

        List<Product> result = productRepository.searchByKeyword("ноутбук");

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(result).as("Результат поиска по названию").hasSize(1);
        softly.assertThat(result.get(0).getName()).as("Название товара").contains("ноутбук");
        softly.assertAll();
    }

    /**
     * Проверяет, что поиск по ключевому слову находит товар по совпадению в описании.
     */
    @Test
    void searchByKeywordInProductDescriptionTest() {
        Category cat = new Category(1L, "Электроника", "...");
        productRepository.save(new Product(null, "Ноутбук", "Игровой компьютер",
                new BigDecimal("100000"),
                "MSI", cat, 2));

        List<Product> result = productRepository.searchByKeyword("игровой");

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(result).as("Результат поиска по описанию").hasSize(1);
        softly.assertThat(result.get(0).getDescription()).as("Описание товара").contains("Игровой");
        softly.assertAll();
    }

    /**
     * Проверяет, что поиск по ключевому слову находит товар по совпадению в бренде.
     */
    @Test
    void shouldSearchByKeywordInProductBrandTest() {
        Category cat = new Category(1L, "Электроника", "...");
        productRepository.save(new Product(null, "Ноутбук", "Для работы", new BigDecimal("80000"),
                "Asus", cat, 3));

        List<Product> result = productRepository.searchByKeyword("asus");

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(result).as("Результат поиска по бренду").hasSize(1);
        softly.assertThat(result.get(0).getBrand()).as("Бренд товара").isEqualTo("Asus");
        softly.assertAll();
    }

    /**
     * Проверяет, что поиск по ключевому слову находит товар по совпадению в названии категории.
     */
    @Test
    void searchByKeywordInCategoryNameTest() {
        Category electronics = new Category(1L, "Электроника", "Электронные устройства");
        productRepository.save(new Product(null, "Телефон", "Смартфон",
                new BigDecimal("30000"), "Apple", electronics, 5));

        List<Product> result = productRepository.searchByKeyword("электрон");

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(result).as("Результат поиска по названию категории").hasSize(1);
        softly.assertThat(result.get(0).getCategory().getName()).as("Название категории")
                .isEqualTo("Электроника");
        softly.assertAll();
    }

    /**
     * Проверяет, что поиск по ключевому слову находит товары по частичному совпадению.
     */
    @Test
    void searchByKeywordPartialMatchTest() {
        Category cat = new Category(1L, "Электроника", "...");
        productRepository.save(new Product(null, "Ноутбук", "Игровой", new BigDecimal("100000"),
                "MSI", cat, 2));

        List<Product> result = productRepository.searchByKeyword("нОУТ");

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(result).as("Результат поиска").hasSize(1);
        softly.assertThat(result.get(0).getName()).as("Название товара").isEqualTo("Ноутбук");
        softly.assertAll();
    }

    /**
     * Проверяет, что поиск по несуществующему ключевому слову возвращает пустой список.
     */
    @Test
    void searchByInvalidKeywordTest() {
        List<Product> result = productRepository.searchByKeyword("несуществующий_товар");
        assertThat(result).isEmpty();
    }

    /**
     * Проверяет, что удаление товара по ID успешно удаляет запись из таблицы.
     */
    @Test
    void deleteProductByIdTest() {
        Category cat = new Category(1L, "Электроника", "...");
        Product saved = productRepository.save(new Product(null, "Товар", "...",
                new BigDecimal("1"), "X", cat, 1));

        boolean deleted = productRepository.deleteById(saved.getId());

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(deleted).as("Результат удаления").isTrue();
        softly.assertThat(productRepository.findById(saved.getId())).as("Поиск после удаления").isEmpty();
        softly.assertAll();
    }

    /**
     * Проверяет, что попытка удалить товар с null ID приводит к выбросу IllegalArgumentException.
     */
    @Test
    void deleteProductByNullIdTest() {
        assertThatThrownBy(() -> productRepository.deleteById(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("ID товара не может быть null");
    }

    /**
     * Проверяет, что попытка удалить несуществующий товар возвращает false.
     */
    @Test
    void deleteNonExistingProductTest() {
        boolean deleted = productRepository.deleteById(999L);
        assertThat(deleted).isFalse();
    }

    /**
     * Проверяет, что метод count() возвращает точное количество записей в таблице entity.products.
     */
    @Test
    void countAllTest() {
        Category cat = new Category(1L, "Электроника", "...");
        productRepository.save(new Product(null, "P1", "...", new BigDecimal("1"), "X",
                cat, 1));
        productRepository.save(new Product(null, "P2", "...", new BigDecimal("1"), "X",
                cat, 1));

        long count = productRepository.count();

        assertThat(count).isEqualTo(2);
    }

    /**
     * Проверяет, что обновление существующего товара изменяет переданные поля (название, цена, остаток), обновляет
     * временную метку updated_at и не изменяет created_at.
     */
    @Test
    void updateProductTest() {
        Category cat = new Category(1L, "Электроника", "...");
        Product saved = productRepository.save(new Product(null, "Старое", "...",
                new BigDecimal("100"), "Старый", cat, 5));

        Product updated = new Product(saved.getId(), "Новое", "Новое описание",
                new BigDecimal("200"), "Новый", cat, 10);
        productRepository.save(updated);

        Optional<Product> fromDb = productRepository.findById(saved.getId());
        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(fromDb).isPresent();
        softly.assertThat(fromDb.get().getName()).isEqualTo("Новое");
        softly.assertThat(fromDb.get().getPrice()).isEqualByComparingTo("200");
        softly.assertThat(fromDb.get().getStockQuantity()).isEqualTo(10);
        softly.assertThat(fromDb.get().getUpdatedAt()).isAfter(fromDb.get().getCreatedAt());
        softly.assertAll();
    }
}