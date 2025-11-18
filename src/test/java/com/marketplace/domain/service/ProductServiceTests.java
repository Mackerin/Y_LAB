package com.marketplace.domain.service;

import com.marketplace.application.port.out.ProductRepository;
import com.marketplace.domain.model.Product;
import com.marketplace.domain.model.Category;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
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

@ExtendWith(MockitoExtension.class)
@DisplayName("Тесты для ProductService")
class ProductServiceTests {

    @Mock
    private ProductRepository productRepository;
    private ProductService productService;
    private Category testCategory;

    @BeforeEach
    void setUp() {
        productService = new ProductService(productRepository);
        testCategory = new Category(1L, "Электроника", "Электронные устройства");
    }

    @Test
    @DisplayName("При добавлении товара устанавливаются временные метки создания и обновления")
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

    @Test
    @DisplayName("Попытка добавить товар с пустым или null названием вызывает исключение")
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

    @Test
    @DisplayName("Попытка добавить товар с null или отрицательной ценой вызывает исключение")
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

    @Test
    @DisplayName("Получение существующего товара по ID возвращает корректный объект")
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

    @Test
    @DisplayName("Попытка получить несуществующий товар вызывает исключение")
    void getNonExistingProductTest() {
        Long productId = 999L;
        when(productRepository.findById(productId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProductById(productId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Товар не найден с ID");
    }

    @Test
    @DisplayName("Удаление существующего товара завершается успешно")
    void deleteExistingProductTest() {
        Long productId = 1L;
        when(productRepository.deleteById(productId)).thenReturn(true);

        boolean result = productService.deleteProduct(productId);

        assertThat(result).isTrue();
        verify(productRepository, times(1)).deleteById(productId);
    }

    @Test
    @DisplayName("Удаление несуществующего товара завершается неуспешно")
    void deleteNonExistingProductTest() {
        Long productId = 999L;
        when(productRepository.deleteById(productId)).thenReturn(false);

        boolean result = productService.deleteProduct(productId);

        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("Фильтрация по существующему ID категории возвращает корректные товары")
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
        verify(productRepository).findByCategory(realCategory);
    }

    @Test
    @DisplayName("Фильтрация по несуществующему ID категории вызывает исключение")
    void findByCategoryIdWithNonExistentIdTest() {
        Long invalidCategoryId = 999L;

        assertThatThrownBy(() -> productService.findByCategoryId(invalidCategoryId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Категория с ID " + invalidCategoryId + " не найдена");
    }

    @Test
    @DisplayName("Фильтрация по null ID категории вызывает исключение")
    void findByCategoryIdWithNullIdTest() {
        assertThatThrownBy(() -> productService.findByCategoryId(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ID категории должен быть положительным числом");
    }

    @Test
    @DisplayName("Фильтрация по неположительному ID категории вызывает исключение")
    void findByCategoryIdWithNonPositiveIdTest() {
        assertThatThrownBy(() -> productService.findByCategoryId(0L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ID категории должен быть положительным числом");

        assertThatThrownBy(() -> productService.findByCategoryId(-5L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ID категории должен быть положительным числом");
    }

    @Test
    @DisplayName("Повторный запрос товаров по ID категории использует кэш")
    void findByCategoryIdCachingTest() {
        Long categoryId = 1L;
        Category realCategory = getRealCategoryById(categoryId);
        Product product = createTestProduct();
        when(productRepository.findByCategory(realCategory)).thenReturn(List.of(product));

        productService.findByCategoryId(categoryId);
        productService.findByCategoryId(categoryId);

        verify(productRepository).findByCategory(realCategory);
    }

    @Test
    @DisplayName("Поиск товаров по ключевому слову в названии возвращает совпадения")
    void searchProductsByNameTest() {
        Product product = createTestProduct();
        when(productRepository.searchByKeyword("Тест")).thenReturn(List.of(product));

        List<Product> results = productService.searchProducts("Тест");

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getName()).contains("Тест");
    }

    @Test
    @DisplayName("Поиск товаров по ключевому слову в описании возвращает совпадения")
    void searchProductsByDescriptionTest() {
        Product product = createTestProduct();
        when(productRepository.searchByKeyword("Тестовое")).thenReturn(List.of(product));

        List<Product> results = productService.searchProducts("Тестовое");

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getDescription()).contains("Тестовое");
    }

    @Test
    @DisplayName("Поиск товаров по ключевому слову в бренде возвращает совпадения")
    void searchProductsByBrandTest() {
        Product product = createTestProduct();
        when(productRepository.searchByKeyword("ТестБренд")).thenReturn(List.of(product));

        List<Product> results = productService.searchProducts("ТестБренд");

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getBrand()).contains("ТестБренд");
    }

    @Test
    @DisplayName("Поиск с пустым или null ключевым словом вызывает исключение")
    void searchWithEmptyOrNullKeywordTest() {
        assertThatThrownBy(() -> productService.searchProducts(""))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Ключевое слово для поиска не может быть пустым или null");

        assertThatThrownBy(() -> productService.searchProducts(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Ключевое слово для поиска не может быть пустым или null");
    }

    @Test
    @DisplayName("Поиск без совпадений возвращает пустой список")
    void searchWithNoMatchesTest() {
        when(productRepository.searchByKeyword("НесуществующийПродукт")).thenReturn(List.of());

        List<Product> results = productService.searchProducts("НесуществующийПродукт");

        assertThat(results).isEmpty();
    }

    @Test
    @DisplayName("Фильтрация по бренду возвращает совпадающие товары")
    void filterByBrandTest() {
        Product product = createTestProduct();
        when(productRepository.findByBrand("ТестБренд")).thenReturn(List.of(product));

        List<Product> results = productService.findByBrand("ТестБренд");

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getBrand()).isEqualTo("ТестБренд");
    }

    @Test
    @DisplayName("Фильтрация по бренду без совпадений возвращает пустой список")
    void filterByBrandWithNoMatchesTest() {
        when(productRepository.findByBrand("НесуществующийБренд")).thenReturn(List.of());

        List<Product> results = productService.findByBrand("НесуществующийБренд");

        assertThat(results).isEmpty();
    }

    @Test
    @DisplayName("Фильтрация по категории возвращает совпадающие товары")
    void filterByCategoryTest() {
        Product product = createTestProduct();
        when(productRepository.findByCategory(testCategory)).thenReturn(List.of(product));

        List<Product> results = productService.findByCategory(testCategory);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getCategory()).isEqualTo(testCategory);
    }

    @Test
    @DisplayName("Фильтрация по диапазону цен возвращает корректные товары")
    void filterByPriceRangeTest() {
        Product product = createTestProduct();
        when(productRepository.findByPriceRange(new BigDecimal("50.00"), new BigDecimal("150.00")))
                .thenReturn(List.of(product));

        List<Product> results = productService.findByPriceRange(new BigDecimal("50.00"), new BigDecimal("150.00"));

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getPrice()).isBetween(new BigDecimal("50.00"), new BigDecimal("150.00"));
    }

    @Test
    @DisplayName("Фильтрация по диапазону цен с min > max вызывает исключение")
    void filterByPriceRangeWithMinGreaterThanMaxTest() {
        assertThatThrownBy(() -> productService.findByPriceRange(new BigDecimal("150.00"),
                new BigDecimal("50.00")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Минимальная цена не может превышать максимальную");
    }

    @Test
    @DisplayName("Повторный запрос товара по ID использует кэш")
    void getProductByIdTwiceTest() {
        Long productId = 1L;
        Product product = createTestProduct();
        when(productRepository.findById(productId)).thenReturn(Optional.of(product));

        productService.getProductById(productId);
        productService.getProductById(productId);

        verify(productRepository).findById(productId);
    }

    @Test
    @DisplayName("После добавления товара кэш поисковых запросов очищается")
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

    @Test
    @DisplayName("После обновления товара кэш поисковых запросов очищается")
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

    @Test
    @DisplayName("После удаления товара кэш поисковых запросов очищается")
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

    @Test
    @DisplayName("Метод getAvailableCategories возвращает предопределённые категории")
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

    @Test
    @DisplayName("Метод getAllProducts возвращает все товары из репозитория")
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

    @Test
    @DisplayName("Метод getTotalProducts возвращает правильное количество товаров")
    void getTotalProductsTest() {
        when(productRepository.count()).thenReturn(2L);
        int total = productService.getTotalProducts();
        assertThat(total).isEqualTo(2);
    }

    @Test
    @DisplayName("Метод getSystemMetrics возвращает корректную структуру метрик")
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

    @Test
    @DisplayName("Обновление существующего товара завершается успешно и обновляется временная метка")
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

    @Test
    @DisplayName("Обновление несуществующего товара завершается неуспешно")
    void updateNonExistingProductTest() {
        Product product = createTestProduct();
        product.setId(999L);
        when(productRepository.findById(999L)).thenReturn(Optional.empty());

        boolean result = productService.updateProduct(product);

        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("Попытка обновить товар с null ID вызывает исключение")
    void updateProductWithNullIdTest() {
        Product product = createTestProduct();
        product.setId(null);

        assertThatThrownBy(() -> productService.updateProduct(product))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ID товара должен быть положительным");
    }

    private Product createTestProductWithoutTimestamps() {
        return new Product(null, "Тестовый товар", "Тестовое описание",
                new BigDecimal("100.00"), "ТестБренд", testCategory, 10);
    }

    private Product mockProductWithTimestamps() {
        Product product = new Product(1L, "Тестовый товар", "Тестовое описание",
                new BigDecimal("100.00"), "ТестБренд", testCategory, 10);
        product.setCreatedAt(LocalDateTime.now().minusHours(1));
        product.setUpdatedAt(LocalDateTime.now());
        return product;
    }

    private Product createTestProduct() {
        return new Product(1L, "Тестовый товар", "Тестовое описание",
                new BigDecimal("100.00"), "ТестБренд", testCategory, 10);
    }

    private Category getRealCategoryById(Long id) {
        return productService.getAvailableCategories().stream()
                .filter(cat -> cat.getId().equals(id))
                .findFirst()
                .orElseThrow();
    }
}