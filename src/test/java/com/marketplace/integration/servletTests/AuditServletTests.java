package com.marketplace.integration.servletTests;

import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Интеграционные тесты для AuditServlet")
public class AuditServletTests extends BaseHttpIntegrationTest {

    @Test
    @DisplayName("Получение журнала аудита возвращает статус 200")
    void getAuditLogTest() throws Exception {
        createAuditRecordViaLogin();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/audit"))
                .GET()
                .build();

        HttpResponse<String> response = sendRequest(request);

        assertThat(response.statusCode()).isEqualTo(200);
    }

    @Test
    @DisplayName("Получение журнала аудита возвращает валидный JSON-массив")
    void getAuditLogWithValidJsonTest() throws Exception {
        createAuditRecordViaLogin();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/audit"))
                .GET()
                .build();

        HttpResponse<String> response = sendRequest(request);
        String responseBody = response.body();

        assertThat(responseBody).startsWith("[");
        assertThat(responseBody).endsWith("]");
    }

    @Test
    @DisplayName("Получение журнала аудита возвращает записи с правильной структурой")
    void getAuditLogWithCorrectStructureTest() throws Exception {
        createAuditRecordViaLogin();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/audit"))
                .GET()
                .build();

        HttpResponse<String> response = sendRequest(request);
        String responseBody = response.body();

        assertThat(responseBody).contains("\"id\"");
        assertThat(responseBody).contains("\"userId\"");
        assertThat(responseBody).contains("\"username\"");
        assertThat(responseBody).contains("\"action\"");
        assertThat(responseBody).contains("\"entityType\"");
        assertThat(responseBody).contains("\"entityId\"");
        assertThat(responseBody).contains("\"timestamp\"");
    }

    @Test
    @DisplayName("Получение журнала аудита возвращает корректно заполненные объекты")
    void getAuditLogWithCorrectObjectsTest() throws Exception {
        createAuditRecordViaLogin();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/audit"))
                .GET()
                .build();

        HttpResponse<String> response = sendRequest(request);
        List<Map<String, Object>> auditLogs = objectMapper.readValue(response.body(), List.class);

        assertThat(auditLogs).isNotEmpty();

        Map<String, Object> firstLog = auditLogs.get(0);
        assertThat(firstLog).containsKeys("id", "userId", "username", "action", "entityType", "entityId", "timestamp");
        assertThat(firstLog.get("username")).isEqualTo("admin");
        assertThat(firstLog.get("action")).isEqualTo("TEST");
    }

    @Test
    @DisplayName("Получение пустого журнала аудита возвращает пустой массив")
    void getEmptyAuditLogTest() throws Exception {
        clearAuditLog();

        HttpRequest auditRequest = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/audit"))
                .GET()
                .build();

        HttpResponse<String> auditResponse = sendRequest(auditRequest);

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(auditResponse.statusCode()).isEqualTo(200);
        softly.assertThat(auditResponse.body()).isEqualTo("[]");
        softly.assertAll();
    }
}