package com.marketplace.integration.servletTests;

import com.marketplace.dto.ProductDto;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Интеграционные тесты для ProductServlet")
public class ProductServletTests extends BaseHttpIntegrationTest {

    @Test
    @DisplayName("Получение всех товаров возвращает статус 200 и JSON-массив")
    void getAllProductsTest() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/products"))
                .GET()
                .timeout(Duration.ofSeconds(10))
                .build();

        HttpResponse<String> response = sendRequest(request);

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(response.statusCode())
                .as("HTTP статус")
                .isEqualTo(200);
        softly.assertThat(response.body())
                .as("Тело ответа")
                .startsWith("[");
        softly.assertAll();
    }

    @Test
    @DisplayName("Получение всех товаров возвращает корректную структуру товаров")
    void getAllProductsWithCorrectStructureTest() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/products"))
                .GET()
                .build();

        HttpResponse<String> response = sendRequest(request);
        List<Map<String, Object>> products = objectMapper.readValue(response.body(), List.class);

        if (!products.isEmpty()) {
            Map<String, Object> firstProduct = products.get(0);
            assertThat(firstProduct).containsKeys("id", "name", "description", "price", "brand", "categoryId",
                    "stockQuantity");
        }
    }

    @Test
    @DisplayName("Получение товара по ID возвращает корректный товар")
    void getProductByIdTest() throws Exception {
        String sessionId = loginAsAdmin();
        Long productId = createProductAndGetId(sessionId);

        HttpRequest getRequest = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/products/" + productId))
                .GET()
                .build();

        HttpResponse<String> response = sendRequest(getRequest);

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(response.statusCode()).isEqualTo(200);
        softly.assertThat(response.body()).contains("\"id\"", String.valueOf(productId));
        softly.assertAll();
    }

    @Test
    @DisplayName("Получение несуществующего товара по ID возвращает статус 404")
    void getProductByNonExistentIdTest() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/products/999999"))
                .GET()
                .build();

        HttpResponse<String> response = sendRequest(request);

        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    @DisplayName("Создание товара с аутентификацией создает товар")
    void createProductTest() throws Exception {
        String sessionId = loginAsAdmin();
        ProductDto dto = createValidProductDto();
        String json = objectMapper.writeValueAsString(dto);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/products"))
                .header("Content-Type", "application/json")
                .header("Cookie", sessionId)
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response = sendRequest(request);

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(response.statusCode()).isEqualTo(201);
        softly.assertThat(response.body()).contains("\"name\"", "\"Тестовый товар\"");
        softly.assertAll();
    }

    @Test
    @DisplayName("Создание товара без аутентификации возвращает статус 401")
    void createProductWithoutAuthTest() throws Exception {
        ProductDto dto = new ProductDto(null, "Тест", "Описание", new BigDecimal("100"),
                "Бренд", 1L, 10);
        String json = objectMapper.writeValueAsString(dto);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/products"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response = sendRequest(request);

        assertThat(response.statusCode()).isEqualTo(401);
    }

    @Test
    @DisplayName("Создание товара с невалидными данными возвращает статус 400")
    void createProductWithInvalidDataTest() throws Exception {
        restoreTestUsers();
        String sessionId = loginAsAdmin();

        ProductDto dto = new ProductDto(null, "", null, new BigDecimal("-10"), "",
                null, -5);
        String json = objectMapper.writeValueAsString(dto);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/products"))
                .header("Content-Type", "application/json")
                .header("Cookie", sessionId)
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response = sendRequest(request);

        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    @DisplayName("Успешное обновление товара по ID")
    void updateProductTest() throws Exception {
        String sessionId = loginAsAdmin();
        Long productId = createProductAndGetId(sessionId);

        ProductDto updateDto = createUpdateProductDto(productId);
        String updateJson = objectMapper.writeValueAsString(updateDto);

        HttpRequest updateRequest = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/products/" + productId))
                .header("Content-Type", "application/json")
                .header("Cookie", sessionId)
                .PUT(HttpRequest.BodyPublishers.ofString(updateJson))
                .build();

        HttpResponse<String> updateResponse = sendRequest(updateRequest);

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(updateResponse.statusCode()).isEqualTo(200);
        softly.assertThat(updateResponse.body()).contains("\"name\"", "\"Обновленное название\"");
        softly.assertAll();
    }

    @Test
    @DisplayName("Обновление товара с неподходящим ID возвращает 400")
    void updateProductWithMismatchedIdTest() throws Exception {
        String sessionId = loginAsAdmin();
        Long realProductId = createProductAndGetId(sessionId);
        Long fakeProductId = realProductId + 1000;

        ProductDto updateDto = createUpdateProductDto(realProductId);
        String updateJson = objectMapper.writeValueAsString(updateDto);

        HttpRequest updateRequest = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/products/" + fakeProductId))
                .header("Content-Type", "application/json")
                .header("Cookie", sessionId)
                .PUT(HttpRequest.BodyPublishers.ofString(updateJson))
                .build();

        HttpResponse<String> updateResponse = sendRequest(updateRequest);

        assertThat(updateResponse.statusCode()).isEqualTo(400);
    }

    @Test
    @DisplayName("Поиск товаров по ключевому слову возвращает статус 200 и JSON-массив")
    void searchProductsByKeywordTest() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/products/search?keyword=ноутбук"))
                .GET()
                .build();

        HttpResponse<String> response = sendRequest(request);

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(response.statusCode())
                .as("HTTP статус")
                .isEqualTo(200);
        softly.assertThat(response.body())
                .as("Тело ответа")
                .startsWith("[");
        softly.assertAll();
    }

    @Test
    @DisplayName("Успешное удаление товара")
    void deleteProductTest() throws Exception {
        String sessionId = loginAsAdmin();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/products/1"))
                .header("Cookie", sessionId)
                .DELETE()
                .build();

        HttpResponse<String> response = sendRequest(request);

        assertThat(response.statusCode()).isIn(204, 404);
    }

    @Test
    @DisplayName("Попытка удалить товар без аутентификации возвращает 401")
    void deleteProductWithoutAuthTest() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/products/1"))
                .DELETE()
                .build();

        HttpResponse<String> response = sendRequest(request);

        assertThat(response.statusCode()).isEqualTo(401);
    }

    @Test
    @DisplayName("Попытка удалить товар с некорректным ID возвращает 400")
    void deleteProductWithInvalidIdTest() throws Exception {
        String sessionId = loginAsAdmin();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/products/invalid"))
                .header("Cookie", sessionId)
                .DELETE()
                .build();

        HttpResponse<String> response = sendRequest(request);

        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    @DisplayName("Поиск товаров по ключевому слову без параметра keyword возвращает 400")
    void searchProductsWithoutKeywordTest() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/products/search"))
                .GET()
                .build();

        HttpResponse<String> response = sendRequest(request);

        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    @DisplayName("Поиск товаров по пустому ключевому слову возвращает 400")
    void searchProductsWithEmptyKeywordTest() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/products/search?keyword="))
                .GET()
                .build();

        HttpResponse<String> response = sendRequest(request);

        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    @DisplayName("Фильтрация товаров по бренду возвращает корректные товары")
    void filterProductsByBrandTest() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/products/filter?brand=Samsung"))
                .GET()
                .build();

        HttpResponse<String> response = sendRequest(request);

        assertThat(response.statusCode()).isEqualTo(200);
    }

    @Test
    @DisplayName("Фильтрация товаров по категории возвращает корректные товары")
    void filterProductsByCategoryTest() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/products/filter?category=1"))
                .GET()
                .build();

        HttpResponse<String> response = sendRequest(request);

        assertThat(response.statusCode()).isEqualTo(200);
    }

    @Test
    @DisplayName("Фильтрация товаров по категории с некорректным ID возвращает 400")
    void filterProductsByCategoryWithInvalidIdTest() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/products/filter?category=invalid"))
                .GET()
                .build();

        HttpResponse<String> response = sendRequest(request);

        assertThat(response.statusCode()).isEqualTo(400);
    }

    private Long createProductAndGetId(String sessionId) throws Exception {
        ProductDto createDto = createValidProductDto();
        String createJson = objectMapper.writeValueAsString(createDto);

        HttpRequest createRequest = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/products"))
                .header("Content-Type", "application/json")
                .header("Cookie", sessionId)
                .POST(HttpRequest.BodyPublishers.ofString(createJson))
                .build();

        HttpResponse<String> createResponse = sendRequest(createRequest);
        assertThat(createResponse.statusCode()).isEqualTo(201);

        Map<String, Object> createdProduct = objectMapper.readValue(createResponse.body(), Map.class);
        return ((Number) createdProduct.get("id")).longValue();
    }

    private ProductDto createValidProductDto() {
        return new ProductDto(
                null,
                "Тестовый товар",
                "Тестовое описание",
                new BigDecimal("1000.00"),
                "Тестовый бренд",
                1L,
                10
        );
    }

    private ProductDto createUpdateProductDto(Long productId) {
        return new ProductDto(
                productId,
                "Обновленное название",
                "Обновленное описание",
                new BigDecimal("2000.00"),
                "Обновленный бренд",
                2L,
                20
        );
    }
}