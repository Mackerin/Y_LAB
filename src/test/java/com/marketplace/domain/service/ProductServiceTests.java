package com.marketplace.domain.service;

import com.marketplace.application.port.out.ProductRepository;
import com.marketplace.domain.model.Product;
import com.marketplace.domain.model.Category;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.SoftAssertions.assertSoftly;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Набор unit-тестов для ProductService.
 * Проверяет бизнес-логику управления товарами, валидацию входных данных,
 * поиск, фильтрацию, кэширование, метрики и обработку ошибок.
 */
@ExtendWith(MockitoExtension.class)
class ProductServiceTests {

    @Mock
    private ProductRepository productRepository;
    private ProductService productService;
    private Category testCategory;

    /**
     * Инициализирует тестовые зависимости перед каждым тестом.
     */
    @BeforeEach
    void setUp() {
        productService = new ProductService(productRepository);
        testCategory = new Category(1L, "Электроника", "Электронные устройства");
    }

    /**
     * Проверяет, что временные метки устанавливаются при добавлении товара.
     */
    @Test
    void addProductWithTimestampsTest() {
        Product product = createTestProductWithoutTimestamps();
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            p.setId(1L);
            return p;
        });

        Product result = productService.addProduct(product);

        assertSoftly(softly -> {
            softly.assertThat(result.getCreatedAt())
                    .as("Время создания должно быть установлено")
                    .isNotNull();
            softly.assertThat(result.getUpdatedAt())
                    .as("Время обновления должно быть установлено")
                    .isNotNull();
            softly.assertThat(result.getCreatedAt())
                    .as("Время создания и обновления должны совпадать при создании")
                    .isEqualTo(result.getUpdatedAt());
        });
    }

    /**
     * Проверяет, что при попытке добавить товар с пустым или null названием выбрасывается исключение.
     */
    @Test
    void addProductWithEmptyOrNullNameTest() {
        Product emptyNameProduct = new Product();
        emptyNameProduct.setName("");
        emptyNameProduct.setPrice(new BigDecimal("100.00"));
        emptyNameProduct.setStockQuantity(10);
        emptyNameProduct.setCategory(testCategory);

        assertThatThrownBy(() -> productService.addProduct(emptyNameProduct))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Название товара не может быть пустым или null");

        Product nullNameProduct = new Product();
        nullNameProduct.setName(null);
        nullNameProduct.setPrice(new BigDecimal("100.00"));
        nullNameProduct.setStockQuantity(10);
        nullNameProduct.setCategory(testCategory);

        assertThatThrownBy(() -> productService.addProduct(nullNameProduct))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Название товара не может быть пустым или null");
    }

    /**
     * Проверяет, что при попытке добавить товар с null или отрицательной ценой выбрасывается исключение.
     */
    @Test
    void addProductWithNullOrNegativePriceTest() {
        Product nullPriceProduct = new Product();
        nullPriceProduct.setName("Товар с null ценой");
        nullPriceProduct.setPrice(null);
        nullPriceProduct.setStockQuantity(5);
        nullPriceProduct.setCategory(testCategory);

        assertThatThrownBy(() -> productService.addProduct(nullPriceProduct))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Цена не может быть null или отрицательной");

        Product negativePriceProduct = new Product();
        negativePriceProduct.setName("Товар с отрицательной ценой");
        negativePriceProduct.setPrice(new BigDecimal("-10.00"));
        negativePriceProduct.setStockQuantity(5);
        negativePriceProduct.setCategory(testCategory);

        assertThatThrownBy(() -> productService.addProduct(negativePriceProduct))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Цена не может быть null или отрицательной");
    }

    /**
     * Проверяет, что при получении существующего товара по ID возвращается корректный объект.
     */
    @Test
    void getExistingProductTest() {
        Long productId = 1L;
        Product expectedProduct = createTestProduct();
        when(productRepository.findById(productId)).thenReturn(Optional.of(expectedProduct));

        Product result = productService.getProductById(productId);

        assertSoftly(softly -> {
            softly.assertThat(result)
                    .as("Результат не должен быть null")
                    .isNotNull();
            softly.assertThat(result)
                    .as("Возвращённый товар должен совпадать с ожидаемым")
                    .isEqualTo(expectedProduct);
        });
    }

    /**
     * Проверяет, что при попытке получить несуществующий товар выбрасывается исключение.
     */
    @Test
    void getNonExistingProductTest() {
        Long productId = 999L;
        when(productRepository.findById(productId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProductById(productId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Товар не найден с ID");
    }

    /**
     * Проверяет, что при удалении существующего товара операция завершается успешно.
     */
    @Test
    void deleteExistingProductTest() {
        Long productId = 1L;
        when(productRepository.deleteById(productId)).thenReturn(true);

        boolean result = productService.deleteProduct(productId);

        assertThat(result).isTrue();
        verify(productRepository, times(1)).deleteById(productId);
    }

    /**
     * Проверяет, что при удалении несуществующего товара операция завершается неуспешно.
     */
    @Test
    void deleteNonExistingProductTest() {
        Long productId = 999L;
        when(productRepository.deleteById(productId)).thenReturn(false);

        boolean result = productService.deleteProduct(productId);

        assertThat(result).isFalse();
    }

    /**
     * Проверяет, что фильтрация по-существующему ID категории возвращает корректные товары.
     */
    @Test
    void findByCategoryIdWithValidIdTest() {
        Long categoryId = 1L;
        Category realCategory = getRealCategoryById(categoryId);
        Product product = new Product(1L, "Ноутбук", "Мощный ноутбук", new BigDecimal("50000.00"),
                "BrandX",
                realCategory, 5);
        when(productRepository.findByCategory(realCategory)).thenReturn(List.of(product));

        List<Product> results = productService.findByCategoryId(categoryId);

        assertSoftly(softly -> {
            softly.assertThat(results)
                    .as("Должен быть найден ровно один товар")
                    .hasSize(1);
            softly.assertThat(results.get(0).getCategory().getId())
                    .as("ID категории у найденного товара должен совпадать с запрошенным")
                    .isEqualTo(categoryId);
        });
        verify(productRepository, times(1)).findByCategory(realCategory);
    }

    /**
     * Проверяет, что при фильтрации по-несуществующему ID категории выбрасывается исключение.
     */
    @Test
    void findByCategoryIdWithNonExistentIdTest() {
        Long invalidCategoryId = 999L;

        assertThatThrownBy(() -> productService.findByCategoryId(invalidCategoryId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Категория с ID " + invalidCategoryId + " не найдена");
    }

    /**
     * Проверяет, что при фильтрации по null ID категории выбрасывается исключение.
     */
    @Test
    void findByCategoryIdWithNullIdTest() {
        assertThatThrownBy(() -> productService.findByCategoryId(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ID категории должен быть положительным числом");
    }

    /**
     * Проверяет, что при фильтрации по-неположительному ID категории выбрасывается исключение.
     */
    @Test
    void findByCategoryIdWithNonPositiveIdTest() {
        assertThatThrownBy(() -> productService.findByCategoryId(0L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ID категории должен быть положительным числом");

        assertThatThrownBy(() -> productService.findByCategoryId(-5L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ID категории должен быть положительным числом");
    }

    /**
     * Проверяет, что при повторном запросе по ID категории используется кэш.
     */
    @Test
    void findByCategoryIdCachingTest() {
        Long categoryId = 1L;
        Category realCategory = getRealCategoryById(categoryId);
        Product product = new Product(1L, "Ноутбук", "Мощный ноутбук", new BigDecimal("50000.00"),
                "BrandX",
                realCategory, 5);
        when(productRepository.findByCategory(realCategory)).thenReturn(List.of(product));

        productService.findByCategoryId(categoryId);
        productService.findByCategoryId(categoryId);

        verify(productRepository, times(1)).findByCategory(realCategory);
    }

    /**
     * Проверяет, что поиск по ключевому слову в названии возвращает совпадающие товары.
     */
    @Test
    void searchProductsByNameTest() {
        Product product = createTestProduct();
        when(productRepository.searchByKeyword("Тест")).thenReturn(List.of(product));

        List<Product> results = productService.searchProducts("Тест");

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getName()).contains("Тест");
    }

    /**
     * Проверяет, что поиск по ключевому слову в описании возвращает совпадающие товары.
     */
    @Test
    void searchProductsByDescriptionTest() {
        Product product = createTestProduct();
        when(productRepository.searchByKeyword("Тестовое")).thenReturn(List.of(product));

        List<Product> results = productService.searchProducts("Тестовое");

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getDescription()).contains("Тестовое");
    }

    /**
     * Проверяет, что поиск по ключевому слову в бренде возвращает совпадающие товары.
     */
    @Test
    void searchProductsByBrandTest() {
        Product product = createTestProduct();
        when(productRepository.searchByKeyword("ТестБренд")).thenReturn(List.of(product));

        List<Product> results = productService.searchProducts("ТестБренд");

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getBrand()).contains("ТестБренд");
    }

    /**
     * Проверяет, что поиск с пустым или null ключевым словом вызывает исключение.
     */
    @Test
    void searchWithEmptyOrNullKeywordTest() {
        assertThatThrownBy(() -> productService.searchProducts(""))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Ключевое слово для поиска не может быть пустым или null");

        assertThatThrownBy(() -> productService.searchProducts(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Ключевое слово для поиска не может быть пустым или null");
    }

    /**
     * Проверяет, что поиск без совпадений возвращает пустой список.
     */
    @Test
    void searchWithNoMatchesTest() {
        when(productRepository.searchByKeyword("НесуществующийПродукт")).thenReturn(List.of());

        List<Product> results = productService.searchProducts("НесуществующийПродукт");

        assertThat(results).isEmpty();
    }

    /**
     * Проверяет, что фильтрация по бренду возвращает совпадающие товары.
     */
    @Test
    void filterByBrandTest() {
        Product product = createTestProduct();
        when(productRepository.findByBrand("ТестБренд")).thenReturn(List.of(product));

        List<Product> results = productService.findByBrand("ТестБренд");

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getBrand()).isEqualTo("ТестБренд");
    }

    /**
     * Проверяет, что фильтрация по бренду без совпадений возвращает пустой список.
     */
    @Test
    void filterByBrandWithNoMatchesTest() {
        when(productRepository.findByBrand("НесуществующийБренд")).thenReturn(List.of());

        List<Product> results = productService.findByBrand("НесуществующийБренд");

        assertThat(results).isEmpty();
    }

    /**
     * Проверяет, что фильтрация по категории возвращает совпадающие товары.
     */
    @Test
    void filterByCategoryTest() {
        Product product = createTestProduct();
        when(productRepository.findByCategory(testCategory)).thenReturn(List.of(product));

        List<Product> results = productService.findByCategory(testCategory);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getCategory()).isEqualTo(testCategory);
    }

    /**
     * Проверяет, что фильтрация по диапазону цен возвращает корректные товары.
     */
    @Test
    void filterByPriceRangeTest() {
        Product product = createTestProduct();
        when(productRepository.findByPriceRange(new BigDecimal("50.00"), new BigDecimal("150.00")))
                .thenReturn(List.of(product));

        List<Product> results = productService.findByPriceRange(new BigDecimal("50.00"), new BigDecimal("150.00"));

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getPrice()).isBetween(new BigDecimal("50.00"), new BigDecimal("150.00"));
    }

    /**
     * Проверяет, что фильтрация по диапазону цен с min > max вызывает исключение.
     */
    @Test
    void filterByPriceRangeWithMinGreaterThanMaxTest() {
        assertThatThrownBy(() -> productService.findByPriceRange(new BigDecimal("150.00"),
                new BigDecimal("50.00")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Минимальная цена не может превышать максимальную");
    }

    /**
     * Проверяет, что при повторном запросе товара по ID используется кэш.
     */
    @Test
    void getProductByIdTwiceTest() {
        Long productId = 1L;
        Product product = createTestProduct();
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));

        productService.getProductById(productId);
        productService.getProductById(productId);

        verify(productRepository, times(1)).findById(productId);
    }

    /**
     * Проверяет, что после добавления нового товара кэш поисковых запросов очищается.
     */
    @Test
    void addProductWithSearchCacheClearedTest() {
        Product productToAdd = createTestProductWithoutTimestamps();
        Product savedProduct = mockProductWithTimestamps();
        when(productRepository.save(any(Product.class))).thenReturn(savedProduct);
        when(productRepository.searchByKeyword("ТестПродукт")).thenReturn(List.of(savedProduct));

        productService.searchProducts("ТестПродукт");
        productService.addProduct(productToAdd);
        productService.searchProducts("ТестПродукт");

        verify(productRepository, times(2)).searchByKeyword("ТестПродукт");
    }

    /**
     * Проверяет, что после обновления товара кэш поисковых запросов очищается.
     */
    @Test
    void updateProductWithSearchCacheClearedTest() {
        Product product = createTestProduct();
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.save(any())).thenReturn(product);
        when(productRepository.searchByKeyword("ТестПродукт")).thenReturn(List.of(product));

        productService.searchProducts("ТестПродукт");
        productService.updateProduct(product);
        productService.searchProducts("ТестПродукт");

        verify(productRepository, times(2)).searchByKeyword("ТестПродукт");
    }

    /**
     * Проверяет, что после удаления товара кэш поисковых запросов очищается.
     */
    @Test
    void deleteProductWithSearchCacheClearedTest() {
        Long productId = 1L;
        Product product = createTestProduct();
        when(productRepository.deleteById(productId)).thenReturn(true);
        when(productRepository.searchByKeyword("ТестПродукт")).thenReturn(List.of(product), List.of());

        productService.searchProducts("ТестПродукт");
        productService.deleteProduct(productId);
        productService.searchProducts("ТестПродукт");

        verify(productRepository, times(2)).searchByKeyword("ТестПродукт");
    }

    /**
     * Проверяет, что метод getAvailableCategories возвращает предопределенные категории.
     */
    @Test
    void getAvailableCategoriesTest() {
        List<Category> categories = productService.getAvailableCategories();

        assertSoftly(softly -> {
            softly.assertThat(categories)
                    .as("Количество предопределённых категорий")
                    .hasSize(5);
            softly.assertThat(categories)
                    .as("Названия категорий")
                    .extracting(Category::getName)
                    .contains("Электроника", "Книги", "Одежда", "Дом", "Спорт");
        });
    }

    /**
     * Проверяет, что метод getAllProducts возвращает все товары из репозитория.
     */
    @Test
    void getAllProductsTest() {
        Product product1 = createTestProduct();
        Product product2 = new Product(2L, "Другой товар", "Описание",
                new BigDecimal("200.00"), "Бренд2", testCategory, 5);
        when(productRepository.findAll()).thenReturn(List.of(product1, product2));

        List<Product> results = productService.getAllProducts();

        assertSoftly(softly -> {
            softly.assertThat(results)
                    .as("Общее количество товаров")
                    .hasSize(2);
            softly.assertThat(results)
                    .as("Список товаров должен содержать ожидаемые экземпляры")
                    .contains(product1, product2);
        });
    }

    /**
     * Проверяет, что метод getTotalProducts возвращает правильное количество товаров.
     */
    @Test
    void getTotalProductsTest() {
        when(productRepository.count()).thenReturn(2L);
        int total = productService.getTotalProducts();
        assertThat(total).isEqualTo(2);
    }

    /**
     * Проверяет, что метод getSystemMetrics возвращает корректную структуру метрик.
     */
    @Test
    void getSystemMetricsTest() {
        Product product = createTestProduct();
        when(productRepository.findAll()).thenReturn(List.of(product));
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.count()).thenReturn(1L);

        productService.getAllProducts();
        productService.getProductById(1L);
        productService.searchProducts("ТестПродукт");

        Map<String, Object> metrics = productService.getSystemMetrics();

        assertSoftly(softly -> {
            softly.assertThat(metrics)
                    .as("Метрики должны содержать все ожидаемые ключи")
                    .containsKeys("totalProducts", "totalRequests", "systemUptime",
                            "productCacheSize", "searchCacheSize", "cacheHitRate", "requestCounts", "performance");

            softly.assertThat((int) metrics.get("totalProducts"))
                    .as("Общее количество товаров")
                    .isEqualTo(1);

            softly.assertThat((long) metrics.get("totalRequests"))
                    .as("Общее количество запросов должно быть не меньше 3")
                    .isGreaterThanOrEqualTo(3L);
        });
    }

    /**
     * Проверяет, что при обновлении существующего товара операция завершается успешно и обновляется временная метка.
     */
    @Test
    void updateExistingProductTest() {
        Product product = createTestProduct();
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.save(any())).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            p.setUpdatedAt(LocalDateTime.now());
            return p;
        });

        boolean result = productService.updateProduct(product);

        assertSoftly(softly -> {
            softly.assertThat(result)
                    .as("Обновление должно завершиться успешно")
                    .isTrue();
            softly.assertThat(product.getUpdatedAt())
                    .as("Временная метка обновления должна быть установлена")
                    .isNotNull();
        });
    }

    /**
     * Проверяет, что при обновлении несуществующего товара операция завершается неуспешно.
     */
    @Test
    void updateNonExistingProductTest() {
        Product product = createTestProduct();
        product.setId(999L);
        when(productRepository.findById(999L)).thenReturn(Optional.empty());

        boolean result = productService.updateProduct(product);

        assertThat(result).isFalse();
    }

    /**
     * Проверяет, что при обновлении товара с null-ID выбрасывается исключение.
     */
    @Test
    void updateProductWithNullIdTest() {
        Product product = createTestProduct();
        product.setId(null);

        assertThatThrownBy(() -> productService.updateProduct(product))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ID товара должен быть положительным");
    }

    /**
     * Создаёт тестовый товар без временных меток.
     */
    private Product createTestProductWithoutTimestamps() {
        return new Product(null, "Тестовый товар", "Тестовое описание",
                new BigDecimal("100.00"), "ТестБренд", testCategory, 10);
    }

    /**
     * Создаёт тестовый товар с установленными временными метками.
     */
    private Product mockProductWithTimestamps() {
        Product product = new Product(1L, "Тестовый товар", "Тестовое описание",
                new BigDecimal("100.00"), "ТестБренд", testCategory, 10);
        product.setCreatedAt(LocalDateTime.now().minusHours(1));
        product.setUpdatedAt(LocalDateTime.now());
        return product;
    }

    /**
     * Вспомогательный метод для создания тестового товара.
     *
     * @return тестовый товар
     */
    private Product createTestProduct() {
        return new Product(1L, "Тестовый товар", "Тестовое описание",
                new BigDecimal("100.00"), "ТестБренд", testCategory, 10);
    }

    /**
     * Вспомогательный метод для получения категории по её идентификатору.
     * Используется в тестах для обеспечения согласованности
     * между моками и реальными объектами.
     *
     * @param id идентификатор категории
     * @return категория с указанным ID
     */
    private Category getRealCategoryById(Long id) {
        return productService.getAvailableCategories().stream()
                .filter(cat -> cat.getId().equals(id))
                .findFirst()
                .orElseThrow();
    }
}