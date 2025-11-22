package com.marketplace.integration.servletTests;

import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Интеграционные тесты для MetricsServlet")
public class MetricsServletTests extends BaseHttpIntegrationTest {

    @Test
    @DisplayName("Запрос метрик без аутентификации возвращает статус 401 и сообщение об ошибке")
    void getMetricsWithoutAuthTest() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/metrics"))
                .GET()
                .timeout(Duration.ofSeconds(10))
                .build();

        HttpResponse<String> response = sendRequest(request);

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(response.statusCode())
                .as("HTTP статус")
                .isEqualTo(401);
        softly.assertThat(response.body())
                .as("Тело ответа")
                .contains("Требуется аутентификация");
        softly.assertAll();
    }

    @Test
    @DisplayName("Запрос метрик с валидной сессией возвращает статус 200")
    void getMetricsWithValidSessionTest() throws Exception {
        String sessionId = loginAsAdmin();

        HttpRequest metricsRequest = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/metrics"))
                .header("Cookie", sessionId)
                .GET()
                .build();

        HttpResponse<String> metricsResponse = sendRequest(metricsRequest);

        assertThat(metricsResponse.statusCode()).isEqualTo(200);
    }

    @Test
    @DisplayName("Запрос метрик возвращает основные метрики системы")
    void getMetricsWithBasicMetricsTest() throws Exception {
        String sessionId = loginAsAdmin();

        HttpRequest metricsRequest = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/metrics"))
                .header("Cookie", sessionId)
                .GET()
                .build();

        HttpResponse<String> metricsResponse = sendRequest(metricsRequest);
        var jsonNode = objectMapper.readTree(metricsResponse.body());

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(jsonNode.has("totalProducts")).isTrue();
        softly.assertThat(jsonNode.has("systemUptime")).isTrue();
        softly.assertThat(jsonNode.get("systemUptime").asText())
                .matches("\\d+h \\d+m \\d+s");
        softly.assertAll();
    }

    @Test
    @DisplayName("Запрос метрик возвращает данные кэша")
    void getMetricsWithCacheMetricsTest() throws Exception {
        String sessionId = loginAsAdmin();

        HttpRequest metricsRequest = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/metrics"))
                .header("Cookie", sessionId)
                .GET()
                .build();

        HttpResponse<String> metricsResponse = sendRequest(metricsRequest);
        var jsonNode = objectMapper.readTree(metricsResponse.body());

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(jsonNode.has("productCacheSize")).isTrue();
        softly.assertThat(jsonNode.has("searchCacheSize")).isTrue();
        softly.assertThat(jsonNode.has("cacheHitRate")).isTrue();
        softly.assertAll();
    }

    @Test
    @DisplayName("Запрос метрик возвращает статистику запросов")
    void getMetricsWithRequestStatisticsTest() throws Exception {
        String sessionId = loginAsAdmin();

        HttpRequest metricsRequest = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/metrics"))
                .header("Cookie", sessionId)
                .GET()
                .build();

        HttpResponse<String> metricsResponse = sendRequest(metricsRequest);
        var jsonNode = objectMapper.readTree(metricsResponse.body());
        var requestCounts = jsonNode.get("requestCounts");

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(requestCounts.has("ДОБАВЛЕНИЕ")).isTrue();
        softly.assertThat(requestCounts.has("ОБНОВЛЕНИЕ")).isTrue();
        softly.assertThat(requestCounts.has("УДАЛЕНИЕ")).isTrue();
        softly.assertThat(requestCounts.has("ПОИСК")).isTrue();
        softly.assertThat(requestCounts.has("ФИЛЬТРАЦИЯ")).isTrue();
        softly.assertThat(requestCounts.has("ПОЛУЧЕНИЕ_ВСЕХ")).isTrue();
        softly.assertThat(requestCounts.has("ПОЛУЧЕНИЕ_ПО_ID")).isTrue();
        softly.assertAll();
    }

    @Test
    @DisplayName("Запрос метрик возвращает данные о производительности")
    void getMetricsWithPerformanceMetricsTest() throws Exception {
        String sessionId = loginAsAdmin();

        HttpRequest metricsRequest = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/metrics"))
                .header("Cookie", sessionId)
                .GET()
                .build();

        HttpResponse<String> metricsResponse = sendRequest(metricsRequest);
        var jsonNode = objectMapper.readTree(metricsResponse.body());

        assertThat(jsonNode.has("performance")).isTrue();
    }
}