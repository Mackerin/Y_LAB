package com.marketplace.controller;

import com.marketplace.domain.model.Category;
import com.marketplace.domain.model.Product;
import com.marketplace.domain.service.ProductService;
import com.marketplace.domain.service.UserService;
import com.marketplace.dto.CreateProductRequestDto;
import com.marketplace.dto.ProductDto;
import com.marketplace.exceptions.EntityNotFoundException;
import com.marketplace.mapper.CreateProductMapper;
import com.marketplace.mapper.ProductMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("Тесты для ProductController")
class ProductControllerTests {

    @Mock
    private ProductService productService;

    @Mock
    private ProductMapper productMapper;

    @Mock
    private CreateProductMapper createProductMapper;

    @Mock
    private UserService userService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ProductController controller = new ProductController(
                productService, productMapper, createProductMapper, userService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private Category category(Long id, String name) {
        return new Category(id, name, "Описание категории");
    }

    private Product product(Long id, String name, String brand, Integer stock, BigDecimal price, Long categoryId) {
        Product p = new Product();
        p.setId(id);
        p.setName(name);
        p.setDescription("Тестовое описание");
        p.setBrand(brand);
        p.setStockQuantity(stock);
        p.setPrice(price);
        p.setCategory(category(categoryId, "Категория " + categoryId));
        return p;
    }

    private ProductDto productDto(Long id, String name, String brand, Integer stock, BigDecimal price, Long categoryId) {
        return new ProductDto(id, name, "Тестовое описание", price, brand, categoryId, stock);
    }

    private Product defaultProduct() {
        return product(1L, "Товар", "Бренд", 1,
                new BigDecimal("100.00"), 1L);
    }

    private ProductDto defaultProductDto() {
        return productDto(1L, "Товар", "Бренд", 1,
                new BigDecimal("100.00"), 1L);
    }

    @Test
    @DisplayName("Получение всех товаров возвращает 200 и список товаров")
    void getAllProductsTest() throws Exception {
        Product product = defaultProduct();
        ProductDto dto = defaultProductDto();

        when(productService.getAllProducts()).thenReturn(List.of(product));
        when(productMapper.toDto(product)).thenReturn(dto);

        mockMvc.perform(get("/api/products")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    @DisplayName("Получение товара по ID возвращает 200 при существующем ID")
    void getProductByIdTest() throws Exception {
        Product product = defaultProduct();
        ProductDto dto = defaultProductDto();

        when(productService.getProductById(1L)).thenReturn(product);
        when(productMapper.toDto(product)).thenReturn(dto);

        mockMvc.perform(get("/api/products/1")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Товар"));
    }

    @Test
    @DisplayName("Получение товара по ID возвращает 404 Not Found при несуществующем ID")
    void getProductByIdWhenProductDoesNotExistTest() throws Exception {
        when(productService.getProductById(999L)).thenThrow(new EntityNotFoundException("Товар не найден"));

        mockMvc.perform(get("/api/products/999")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Товар не найден"));
    }

    @Test
    @DisplayName("Создание товара возвращает 201 Created при валидных данных и правах админа")
    void createProductWithValidCredentialTest() throws Exception {
        Product entity = product(null, "Часы", "Apple", 3, new BigDecimal("30000.00"),
                3L);
        Product saved = product(5L, "Часы", "Apple", 3, new BigDecimal("30000.00"),
                3L);
        ProductDto dto = productDto(5L, "Часы", "Apple", 3, new BigDecimal("30000.00"),
                3L);

        when(userService.isAdmin()).thenReturn(true);
        when(createProductMapper.toEntity(any(CreateProductRequestDto.class))).thenReturn(entity);
        when(productService.addProduct(entity)).thenReturn(saved);
        when(productMapper.toDto(saved)).thenReturn(dto);

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Часы",
                                  "description": "Описание",
                                  "brand": "Apple",
                                  "stockQuantity": 3,
                                  "price": 30000.00,
                                  "categoryId": 3
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.name").value("Часы"));
    }

    @Test
    @DisplayName("Создание товара возвращает 403 Forbidden при отсутствии прав админа")
    void createProductWhenNotAdminTest() throws Exception {
        when(userService.isAdmin()).thenReturn(false);

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Тест",
                                  "description": "Тест",
                                  "brand": "Test",
                                  "stockQuantity": 1,
                                  "price": 100.00,
                                  "categoryId": 1
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Создание товара возвращает 400 Bad Request при невалидных данных")
    void createProductWhenNameIsEmptyTest() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "",
                                  "description": "Тест",
                                  "brand": "Test",
                                  "stockQuantity": 1,
                                  "price": 100.00,
                                  "categoryId": 1
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.name").value("Название товара не может быть пустым"));
    }

    @Test
    @DisplayName("Обновление товара возвращает 200 при совпадении ID и правах админа")
    void updateProductAdminTest() throws Exception {
        Product entity = product(10L, "Обновлённый", "Brand", 5,
                new BigDecimal("20000.00"), 1L);
        Product refreshed = product(10L, "Обновлённый", "Brand", 5,
                new BigDecimal("20000.00"), 1L);
        ProductDto responseDto = productDto(10L, "Обновлённый", "Brand", 5,
                new BigDecimal("20000.00"), 1L);

        when(userService.isAdmin()).thenReturn(true);
        when(productMapper.toEntity(any(ProductDto.class))).thenReturn(entity);
        when(productService.updateProduct(any(Product.class))).thenReturn(true);
        when(productService.getProductById(10L)).thenReturn(refreshed);
        when(productMapper.toDto(refreshed)).thenReturn(responseDto);

        mockMvc.perform(put("/api/products/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "id": 10,
                                  "name": "Обновлённый",
                                  "description": "Тестовое описание",
                                  "brand": "Brand",
                                  "stockQuantity": 5,
                                  "price": 20000.00,
                                  "categoryId": 1
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Обновлённый"));
    }

    @Test
    @DisplayName("Обновление товара возвращает 400 при несовпадении ID в пути и теле")
    void updateProductWhenIdsMismatchTest() throws Exception {
        when(userService.isAdmin()).thenReturn(true);

        mockMvc.perform(put("/api/products/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "id": 20,
                                  "name": "Тест",
                                  "description": "Тест",
                                  "brand": "Test",
                                  "stockQuantity": 1,
                                  "price": 100.00,
                                  "categoryId": 1
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("ID в пути и в теле запроса не совпадают"));
    }

    @Test
    @DisplayName("Обновление товара возвращает 403 Forbidden при отсутствии прав админа")
    void updateProductWhenNotAdminTest() throws Exception {
        when(userService.isAdmin()).thenReturn(false);

        mockMvc.perform(put("/api/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "id": 1,
                                  "name": "Тест",
                                  "description": "Тест",
                                  "brand": "Test",
                                  "stockQuantity": 1,
                                  "price": 100.00,
                                  "categoryId": 1
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Удаление товара возвращает 204 No Content при наличии прав админа")
    void deleteProductWhenAdminTest() throws Exception {
        when(userService.isAdmin()).thenReturn(true);

        mockMvc.perform(delete("/api/products/7")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());

        verify(productService).deleteProduct(7L);
    }

    @Test
    @DisplayName("Удаление товара возвращает 403 Forbidden при отсутствии прав админа")
    void deleteProductWhenNotAdminTest() throws Exception {
        when(userService.isAdmin()).thenReturn(false);

        mockMvc.perform(delete("/api/products/7")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Удаление несуществующего товара возвращает 404 Not Found")
    void deleteProductWhenProductDoesNotExistTest() throws Exception {
        when(userService.isAdmin()).thenReturn(true);
        doThrow(new EntityNotFoundException("Товар не найден")).when(productService).deleteProduct(999L);

        mockMvc.perform(delete("/api/products/999")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Товар не найден"));
    }

    @Test
    @DisplayName("Поиск товаров по ключевому слову возвращает 200")
    void searchProductsTest() throws Exception {
        Product product = defaultProduct();
        ProductDto dto = defaultProductDto();

        when(productService.searchProducts("телефон")).thenReturn(List.of(product));
        when(productMapper.toDto(product)).thenReturn(dto);

        mockMvc.perform(get("/api/products/search")
                        .param("keyword", "телефон")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    @DisplayName("Фильтрация по бренду возвращает 200")
    void filterByBrandTest() throws Exception {
        Product product = defaultProduct();
        ProductDto dto = defaultProductDto();

        when(productService.findByBrand("Apple")).thenReturn(List.of(product));
        when(productMapper.toDto(product)).thenReturn(dto);

        mockMvc.perform(get("/api/products/filter/brand")
                        .param("brand", "Apple")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    @DisplayName("Фильтрация по категории возвращает 200")
    void filterByCategoryTest() throws Exception {
        Product product = defaultProduct();
        ProductDto dto = defaultProductDto();

        when(productService.findByCategoryId(3L)).thenReturn(List.of(product));
        when(productMapper.toDto(product)).thenReturn(dto);

        mockMvc.perform(get("/api/products/filter/category")
                        .param("categoryId", "3")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    @DisplayName("Фильтрация по ценовому диапазону возвращает 200")
    void filterByPriceRangeTest() throws Exception {
        Product product = defaultProduct();
        ProductDto dto = defaultProductDto();

        when(productService.findByPriceRange(new BigDecimal("1000.00"), new BigDecimal("10000.00")))
                .thenReturn(List.of(product));
        when(productMapper.toDto(product)).thenReturn(dto);

        mockMvc.perform(get("/api/products/filter/price")
                        .param("minPrice", "1000.00")
                        .param("maxPrice", "10000.00")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    @DisplayName("Фильтрация по недопустимому ценовому диапазону возвращает 400 Bad Request")
    void filterByInvalidPriceRangeTest() throws Exception {
        when(productService.findByPriceRange(any(), any()))
                .thenThrow(new IllegalArgumentException("Некорректный диапазон цен"));

        mockMvc.perform(get("/api/products/filter/price")
                        .param("minPrice", "20000.00")
                        .param("maxPrice", "10000.00")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Некорректный диапазон цен"));
    }
}