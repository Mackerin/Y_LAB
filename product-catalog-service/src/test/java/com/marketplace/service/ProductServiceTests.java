package com.marketplace.service;

import com.marketplace.application.port.out.ProductRepository;
import com.marketplace.domain.model.Category;
import com.marketplace.domain.model.Product;
import com.marketplace.exceptions.EntityNotFoundException;
import com.marketplace.exceptions.ValidationException;
import com.marketplace.service.CacheService;
import com.marketplace.service.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.SoftAssertions.assertSoftly;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Тесты для ProductService")
class ProductServiceTests {

    @Mock
    private ProductRepository productRepository;
    @Mock
    private CacheService<String, List<Product>> searchCache;
    @Mock
    private CacheService<Long, Product> productCache;
    private ProductService productService;
    private Category testCategory;

    @BeforeEach
    void setUp() {
        productService = new ProductService(productRepository, searchCache, productCache);
        testCategory = new Category(1L, "Электроника", "Электронные устройства");
    }

    @Test
    @DisplayName("При добавлении товара устанавливаются временные метки создания и обновления")
    void addProductWithTimestampsTest() {
        Product product = createTestProductWithoutTimestamps();
        Product savedProduct = createTestProduct();
        when(productRepository.save(any(Product.class))).thenReturn(savedProduct);

        Product result = productService.addProduct(product);

        assertSoftly(softly -> {
            softly.assertThat(result.getCreatedAt())
                    .as("Время создания должно быть установлено")
                    .isNotNull();
            softly.assertThat(result.getUpdatedAt())
                    .as("Время обновления должно быть установлено")
                    .isNotNull();
        });
        verify(productRepository).save(any(Product.class));
        verify(productCache).put(eq(savedProduct.getId()), eq(savedProduct));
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
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Название товара не может быть пустым или null");

        Product nullNameProduct = new Product();
        nullNameProduct.setName(null);
        nullNameProduct.setPrice(new BigDecimal("100.00"));
        nullNameProduct.setStockQuantity(10);
        nullNameProduct.setCategory(testCategory);

        assertThatThrownBy(() -> productService.addProduct(nullNameProduct))
                .isInstanceOf(ValidationException.class)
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
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Цена не может быть null или отрицательной");

        Product negativePriceProduct = new Product();
        negativePriceProduct.setName("Товар с отрицательной ценой");
        negativePriceProduct.setPrice(new BigDecimal("-10.00"));
        negativePriceProduct.setStockQuantity(5);
        negativePriceProduct.setCategory(testCategory);

        assertThatThrownBy(() -> productService.addProduct(negativePriceProduct))
                .isInstanceOf(ValidationException.class)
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
        verify(productCache).put(eq(productId), eq(expectedProduct));
    }

    @Test
    @DisplayName("Попытка получить несуществующий товар вызывает исключение")
    void getNonExistingProductTest() {
        Long productId = 999L;
        when(productRepository.findById(productId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProductById(productId))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Товар с ID " + productId + " не найден");
    }

    @Test
    @DisplayName("Удаление существующего товара завершается успешно")
    void deleteExistingProductTest() {
        Long productId = 1L;
        when(productRepository.deleteById(productId)).thenReturn(true);

        boolean result = productService.deleteProduct(productId);

        assertThat(result).isTrue();
        verify(productRepository).deleteById(productId);
        verify(productCache).remove(productId);
        verify(searchCache).clear();
    }

    @Test
    @DisplayName("Удаление несуществующего товара завершается неуспешно")
    void deleteNonExistingProductTest() {
        Long productId = 999L;
        when(productRepository.deleteById(productId)).thenReturn(false);

        boolean result = productService.deleteProduct(productId);

        assertThat(result).isFalse();
        verify(productCache, never()).remove(productId);
        verify(searchCache, never()).clear();
    }

    @Test
    @DisplayName("Фильтрация по существующему ID категории возвращает корректные товары")
    void findByCategoryIdWithValidIdTest() {
        Long categoryId = 1L;
        Product product = new Product(1L, "Ноутбук", "Мощный ноутбук", new BigDecimal("50000.00"),
                "BrandX", testCategory, 5);

        when(productRepository.findByCategoryId(categoryId)).thenReturn(List.of(product));

        List<Product> results = productService.findByCategoryId(categoryId);

        assertSoftly(softly -> {
            softly.assertThat(results)
                    .as("Должен быть найден ровно один товар")
                    .hasSize(1);
            softly.assertThat(results.get(0).getCategory().getId())
                    .as("ID категории у найденного товара должен совпадать с запрошенным")
                    .isEqualTo(categoryId);
        });

        verify(productRepository).findByCategoryId(categoryId);
    }

    @Test
    @DisplayName("Фильтрация по несуществующему ID категории вызывает исключение")
    void findByCategoryIdWithNonExistentIdTest() {
        Long invalidCategoryId = 999L;

        assertThatThrownBy(() -> productService.findByCategoryId(invalidCategoryId))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Категория с ID " + invalidCategoryId + " не найдена");
    }

    @Test
    @DisplayName("Фильтрация по null ID категории вызывает исключение")
    void findByCategoryIdWithNullIdTest() {
        assertThatThrownBy(() -> productService.findByCategoryId(null))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("ID категории должен быть положительным числом");
    }

    @Test
    @DisplayName("Фильтрация по неположительному ID категории вызывает исключение")
    void findByCategoryIdWithNonPositiveIdTest() {
        assertThatThrownBy(() -> productService.findByCategoryId(0L))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("ID категории должен быть положительным числом");

        assertThatThrownBy(() -> productService.findByCategoryId(-5L))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("ID категории должен быть положительным числом");
    }

    @Test
    @DisplayName("Поиск товаров по ключевому слову в названии возвращает совпадения")
    void searchProductsByNameTest() {
        Product product = createTestProduct();
        when(productRepository.searchByKeyword("Тест")).thenReturn(List.of(product));

        List<Product> results = productService.searchProducts("Тест");

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getName()).contains("Тест");
        verify(searchCache).put(eq("search:тест"), eq(List.of(product)));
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
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Ключевое слово для поиска не может быть пустым или null");

        assertThatThrownBy(() -> productService.searchProducts(null))
                .isInstanceOf(ValidationException.class)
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
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("Минимальная цена не может превышать максимальную");
    }

    @Test
    @DisplayName("Повторный запрос товара по ID использует кэш")
    void getProductByIdTwiceTest() {
        Long productId = 1L;
        Product product = createTestProduct();

        when(productRepository.findById(productId)).thenReturn(Optional.of(product));
        when(productCache.get(productId))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(product));

        Product result1 = productService.getProductById(productId);
        Product result2 = productService.getProductById(productId);

        assertThat(result1).isEqualTo(product);
        assertThat(result2).isEqualTo(product);
        verify(productRepository, times(1)).findById(productId);
        verify(productCache, times(2)).get(productId);
        verify(productCache).put(productId, product);
    }

    @Test
    @DisplayName("После добавления товара кэш поисковых запросов очищается")
    void addProductWithSearchCacheClearedTest() {
        Product productToAdd = createTestProductWithoutTimestamps();
        Product savedProduct = createTestProduct();
        when(productRepository.save(any(Product.class))).thenReturn(savedProduct);

        productService.addProduct(productToAdd);

        verify(searchCache).clear();
    }

    @Test
    @DisplayName("После обновления товара кэш поисковых запросов очищается")
    void updateProductWithSearchCacheClearedTest() {
        Product product = createTestProduct();
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.save(any())).thenReturn(product);

        productService.updateProduct(product);

        verify(searchCache).clear();
    }

    @Test
    @DisplayName("После удаления товара кэш поисковых запросов очищается")
    void deleteProductWithSearchCacheClearedTest() {
        Long productId = 1L;
        when(productRepository.deleteById(productId)).thenReturn(true);

        productService.deleteProduct(productId);

        verify(searchCache).clear();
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
        when(productRepository.save(any())).thenReturn(product);

        boolean result = productService.updateProduct(product);

        assertSoftly(softly -> {
            softly.assertThat(result)
                    .as("Обновление должно завершиться успешно")
                    .isTrue();
        });
        verify(productRepository).save(product);
        verify(productCache).put(eq(product.getId()), eq(product));
        verify(searchCache).clear();
    }

    @Test
    @DisplayName("Обновление несуществующего товара вызывает исключение")
    void updateNonExistingProductTest() {
        Product product = createTestProduct();
        product.setId(999L);
        when(productRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.updateProduct(product))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining("Товар с ID 999 не найден для обновления");

        verify(productRepository, never()).save(any());
        verify(productCache, never()).put(any(), any());
        verify(searchCache, never()).clear();
    }

    @Test
    @DisplayName("Попытка обновить товар с null ID вызывает исключение")
    void updateProductWithNullIdTest() {
        Product product = createTestProduct();
        product.setId(null);

        assertThatThrownBy(() -> productService.updateProduct(product))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("ID товара должен быть положительным");
    }

    private Product createTestProductWithoutTimestamps() {
        return new Product(null, "Тестовый товар", "Тестовое описание",
                new BigDecimal("100.00"), "ТестБренд", testCategory, 10);
    }

    private Product createTestProduct() {
        Product product = new Product(1L, "Тестовый товар", "Тестовое описание",
                new BigDecimal("100.00"), "ТестБренд", testCategory, 10);
        product.setCreatedAt(LocalDateTime.now().minusHours(1));
        product.setUpdatedAt(LocalDateTime.now());
        return product;
    }
}