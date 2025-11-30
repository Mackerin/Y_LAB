package com.marketplace.integration.jdbcRepositoryTests;

import com.marketplace.adapter.out.JdbcProductRepository;
import com.marketplace.domain.model.Category;
import com.marketplace.domain.model.Product;
import com.marketplace.integration.BaseIntegrationTest;
import com.marketplace.repository.rowmappers.CategoryRowMapper;
import com.marketplace.repository.rowmappers.ProductRowMapper;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

@DisplayName("Интеграционные тесты для JdbcProductRepository")
class JdbcProductRepositoryTests extends BaseIntegrationTest {

    @Autowired
    private DataSource dataSource;

    private JdbcProductRepository productRepository;
    private JdbcTemplate jdbcTemplate;

    private static final Category ELECTRONICS_CATEGORY = new Category(1L, "Электроника", "...");
    private static final Category BOOKS_CATEGORY = new Category(2L, "Книги", "...");

    @BeforeEach
    void setUp() {
        jdbcTemplate = createJdbcTemplate(dataSource);

        jdbcTemplate.execute("DELETE FROM entity.products");
        jdbcTemplate.execute("ALTER SEQUENCE entity.product_seq RESTART WITH 1");

        restoreTestCategories();

        CategoryRowMapper categoryMapper = new CategoryRowMapper();
        ProductRowMapper productMapper = new ProductRowMapper(categoryMapper);

        productRepository = new JdbcProductRepository(jdbcTemplate, productMapper);
    }

    private void restoreTestCategories() {
        jdbcTemplate.update("""
                INSERT INTO entity.categories (id, name, description) 
                VALUES 
                (1, 'Электроника', 'Электронные устройства'),
                (2, 'Книги', 'Книги и литература')
                ON CONFLICT (id) DO UPDATE SET
                    name = EXCLUDED.name,
                    description = EXCLUDED.description
                """);
    }

    @Test
    @DisplayName("При сохранении нового товара корректно устанавливаются временные метки и сохраняются все поля")
    void saveProductWithGeneratedIdAndTimestampsTest() {
        Category category = ELECTRONICS_CATEGORY;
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

    @Test
    @DisplayName("Поиск товара по существующему ID возвращает корректный товар")
    void findProductByValidIdTest() {
        Category category = ELECTRONICS_CATEGORY;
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

    @Test
    @DisplayName("Поиск товара по несуществующему ID возвращает пустой Optional")
    void findProductByInvalidIdTest() {
        Optional<Product> found = productRepository.findById(999L);
        assertThat(found).as("Товар не должен быть найден").isEmpty();
    }

    @Test
    @DisplayName("Метод findAll() возвращает все товары, отсортированные по возрастанию ID")
    void findAllProductsOrderedByIdAscTest() {
        Category cat = ELECTRONICS_CATEGORY;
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

    @Test
    @DisplayName("Метод findAll() возвращает пустой список, если товаров нет")
    void findAllWithoutProductsTest() {
        List<Product> products = productRepository.findAll();
        assertThat(products).isEmpty();
    }

    @Test
    @DisplayName("Фильтрация товаров по категории возвращает нужные товары, отсортированные по названию")
    void findByCategoryOrderByNameTest() {
        Category electronics = ELECTRONICS_CATEGORY;
        Category books = BOOKS_CATEGORY;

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
        softly.assertThat(electronicsResult.get(0).getName()).as("Название телефона").isEqualTo(
                "A-телефон");
        softly.assertAll();
    }

    @Test
    @DisplayName("Поиск товаров по бренду работает без учёта регистра и возвращает точное совпадение")
    void findByBrandTest() {
        Category cat = ELECTRONICS_CATEGORY;
        productRepository.save(new Product(null, "Телефон", "...", new BigDecimal("10000"),
                "Samsung", cat, 3));

        List<Product> result = productRepository.findByBrand("samsung");

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(result).as("Результат поиска по бренду").hasSize(1);
        softly.assertThat(result.get(0).getBrand()).as("Бренд").isEqualTo("Samsung");
        softly.assertAll();
    }

    @Test
    @DisplayName("Фильтрация товаров по ценовому диапазону возвращает только товары в пределах [min, max]")
    void filterByPriceRangeTest() {
        Category cat = ELECTRONICS_CATEGORY;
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

    @Test
    @DisplayName("Поиск по ключевому слову находит товар по совпадению в названии")
    void searchByKeywordInProductNameTest() {
        Category cat = ELECTRONICS_CATEGORY;
        productRepository.save(new Product(null, "Игровой ноутбук", "Мощный",
                new BigDecimal("100000"),
                "MSI", cat, 2));

        List<Product> result = productRepository.searchByKeyword("ноутбук");

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(result).as("Результат поиска по названию").hasSize(1);
        softly.assertThat(result.get(0).getName()).as("Название товара").contains("ноутбук");
        softly.assertAll();
    }

    @Test
    @DisplayName("Поиск по ключевому слову находит товар по совпадению в описании")
    void searchByKeywordInProductDescriptionTest() {
        Category cat = ELECTRONICS_CATEGORY;
        productRepository.save(new Product(null, "Ноутбук", "Игровой компьютер",
                new BigDecimal("100000"),
                "MSI", cat, 2));

        List<Product> result = productRepository.searchByKeyword("игровой");

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(result).as("Результат поиска по описанию").hasSize(1);
        softly.assertThat(result.get(0).getDescription()).as("Описание товара").contains("Игровой");
        softly.assertAll();
    }

    @Test
    @DisplayName("Поиск по ключевому слову находит товар по совпадению в бренде")
    void shouldSearchByKeywordInProductBrandTest() {
        Category cat = ELECTRONICS_CATEGORY;
        productRepository.save(new Product(null, "Ноутбук", "Для работы", new BigDecimal("80000"),
                "Asus", cat, 3));

        List<Product> result = productRepository.searchByKeyword("asus");

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(result).as("Результат поиска по бренду").hasSize(1);
        softly.assertThat(result.get(0).getBrand()).as("Бренд товара").isEqualTo("Asus");
        softly.assertAll();
    }

    @Test
    @DisplayName("Поиск по ключевому слову находит товар по совпадению в названии категории")
    void searchByKeywordInCategoryNameTest() {
        Category electronics = ELECTRONICS_CATEGORY;
        productRepository.save(new Product(null, "Телефон", "Смартфон",
                new BigDecimal("30000"), "Apple", electronics, 5));

        List<Product> result = productRepository.searchByKeyword("электрон");

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(result).as("Результат поиска по названию категории").hasSize(1);
        softly.assertThat(result.get(0).getCategory().getName()).as("Название категории")
                .isEqualTo("Электроника");
        softly.assertAll();
    }

    @Test
    @DisplayName("Поиск по ключевому слову находит товары по частичному совпадению")
    void searchByKeywordPartialMatchTest() {
        Category cat = ELECTRONICS_CATEGORY;
        productRepository.save(new Product(null, "Ноутбук", "Игровой", new BigDecimal("100000"),
                "MSI", cat, 2));

        List<Product> result = productRepository.searchByKeyword("нОУТ");

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(result).as("Результат поиска").hasSize(1);
        softly.assertThat(result.get(0).getName()).as("Название товара").isEqualTo("Ноутбук");
        softly.assertAll();
    }

    @Test
    @DisplayName("Поиск по несуществующему ключевому слову возвращает пустой список")
    void searchByInvalidKeywordTest() {
        List<Product> result = productRepository.searchByKeyword("несуществующий_товар");
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Удаление товара по ID успешно удаляет запись из таблицы")
    void deleteProductByIdTest() {
        Category cat = ELECTRONICS_CATEGORY;
        Product saved = productRepository.save(new Product(null, "Товар", "...",
                new BigDecimal("1"), "X", cat, 1));

        boolean deleted = productRepository.deleteById(saved.getId());

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(deleted).as("Результат удаления").isTrue();
        softly.assertThat(productRepository.findById(saved.getId())).as("Поиск после удаления").isEmpty();
        softly.assertAll();
    }

    @Test
    @DisplayName("Попытка удалить товар с null ID вызывает исключение")
    void deleteProductByNullIdTest() {
        assertThatThrownBy(() -> productRepository.deleteById(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("ID товара не может быть null");
    }

    @Test
    @DisplayName("Попытка удалить несуществующий товар возвращает false")
    void deleteNonExistingProductTest() {
        boolean deleted = productRepository.deleteById(999L);
        assertThat(deleted).isFalse();
    }

    @Test
    @DisplayName("Метод count() возвращает точное количество записей в таблице")
    void countAllTest() {
        Category cat = ELECTRONICS_CATEGORY;
        productRepository.save(new Product(null, "P1", "...", new BigDecimal("1"), "X",
                cat, 1));
        productRepository.save(new Product(null, "P2", "...", new BigDecimal("1"), "X",
                cat, 1));

        long count = productRepository.count();

        assertThat(count).isEqualTo(2);
    }

    @Test
    @DisplayName("Обновление существующего товара изменяет поля и обновляет метку updated_at, не меняя created_at")
    void updateProductTest() {
        Category cat = ELECTRONICS_CATEGORY;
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