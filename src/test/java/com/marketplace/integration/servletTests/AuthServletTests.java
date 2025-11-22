package com.marketplace.integration.servletTests;

import com.marketplace.dto.LoginRequestDto;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Интеграционные тесты для AuthServlet")
public class AuthServletTests extends BaseHttpIntegrationTest {

    @Test
    @DisplayName("При успешном входе возвращается статус 200 и корректная структура JSON ответа")
    void loginWithValidCredentialsTest() throws Exception {
        LoginRequestDto dto = new LoginRequestDto();
        dto.setUsername("admin");
        dto.setPassword("adminPass");

        String json = objectMapper.writeValueAsString(dto);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/auth/login"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response = sendRequest(request);
        String responseBody = response.body();

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(response.statusCode()).isEqualTo(200);
        softly.assertThat(responseBody).contains("\"message\"", "\"Успешный вход\"");
        softly.assertThat(responseBody).contains("\"username\"", "\"admin\"");
        softly.assertThat(responseBody).contains("\"role\"", "\"ADMIN\"");
        softly.assertAll();
    }

    @Test
    @DisplayName("При неверных учетных данных возвращается статус 401 и корректная структура JSON ошибки")
    void loginWithInvalidCredentialsTest() throws Exception {
        LoginRequestDto dto = new LoginRequestDto();
        dto.setUsername("user");
        dto.setPassword("wrongPass");

        String json = objectMapper.writeValueAsString(dto);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/auth/login"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response = sendRequest(request);
        String responseBody = response.body();

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(response.statusCode()).isEqualTo(401);
        softly.assertThat(responseBody).contains("\"error\"", "\"Неверное имя пользователя или пароль\"");
        softly.assertAll();
    }

    @Test
    @DisplayName("При отправке пустого пароля возвращается статус 400")
    void loginWithEmptyPassTest() throws Exception {
        LoginRequestDto dto = new LoginRequestDto();
        dto.setUsername("user");

        String json = objectMapper.writeValueAsString(dto);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/auth/login"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response = sendRequest(request);

        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    @DisplayName("При отправке пустого имени пользователя возвращается статус 400")
    void loginWithEmptyUsernameTest() throws Exception {
        LoginRequestDto dto = new LoginRequestDto();
        dto.setPassword("somePassword");

        String json = objectMapper.writeValueAsString(dto);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/auth/login"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();

        HttpResponse<String> response = sendRequest(request);

        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    @DisplayName("Выход из системы возвращает статус 200 и сообщение об успехе")
    void logoutTest() throws Exception {
        String sessionCookie = loginAsAdmin();

        HttpRequest logoutRequest = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/auth/logout"))
                .header("Cookie", sessionCookie)
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

        HttpResponse<String> logoutResponse = sendRequest(logoutRequest);

        SoftAssertions softly = new SoftAssertions();
        softly.assertThat(logoutResponse.statusCode()).isEqualTo(200);
        softly.assertThat(logoutResponse.body()).contains("Выход выполнен успешно");
        softly.assertAll();
    }

    @Test
    @DisplayName("Выход без предварительного входа возвращает 401")
    void logoutWithoutLoginTest() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/auth/logout"))
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();

        HttpResponse<String> response = sendRequest(request);

        assertThat(response.statusCode()).isEqualTo(401);
    }

    @Test
    @DisplayName("При обращении к несуществующему эндпоинту аутентификации возвращается статус 404")
    void postUnknownAuthEndpointTest() throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/auth/unknown"))
                .POST(HttpRequest.BodyPublishers.ofString("{}"))
                .build();

        HttpResponse<String> response = sendRequest(request);

        assertThat(response.statusCode()).isEqualTo(404);
    }
}