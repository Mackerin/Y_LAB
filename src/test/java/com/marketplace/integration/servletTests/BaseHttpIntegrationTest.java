package com.marketplace.integration.servletTests;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.marketplace.dto.LoginRequestDto;
import com.marketplace.integration.BaseIntegrationTest;
import com.marketplace.servlet.*;
import org.apache.catalina.Context;
import org.apache.catalina.LifecycleException;
import org.apache.catalina.startup.Tomcat;
import org.apache.catalina.webresources.TomcatURLStreamHandlerFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;

import java.io.File;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Базовый абстрактный класс для интеграционных тестов сервлетов. Предоставляет общую инфраструктуру для тестирования
 * сервлетов приложения.
 */
public abstract class BaseHttpIntegrationTest extends BaseIntegrationTest {

    protected static Tomcat tomcat;
    protected static String BASE_URL;
    protected static final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule());

    protected HttpClient httpClient;

    static {
        TomcatURLStreamHandlerFactory.disable();
    }

    /**
     * Настраивает HTTP окружение перед запуском всех тестов. Выполняет настройку системных свойств и запуск встроенного
     * Tomcat сервера.
     *
     * @throws SQLException       если произошла ошибка при работе с базой данных
     * @throws LifecycleException если произошла ошибка при запуске Tomcat
     */
    @BeforeAll
    static void setUpHttp() throws SQLException, LifecycleException {
        setupSystemProperties();
        startTomcat();
    }

    /**
     * Настраивает системные свойства для подключения к тестовой базе данных. Использует параметры запущенного PostgreSQL
     * контейнера.
     */
    private static void setupSystemProperties() {
        System.setProperty("db.url", postgres.getJdbcUrl());
        System.setProperty("db.username", postgres.getUsername());
        System.setProperty("db.password", postgres.getPassword());
        System.setProperty("db.driver", "org.postgresql.Driver");
        System.setProperty("liquibase.liquibaseSchema", "service");
    }

    /**
     * Запускает встроенный Tomcat сервер на случайном порту. Настраивает контекст и регистрирует сервлеты приложения.
     *
     * @throws LifecycleException если произошла ошибка при запуске Tomcat
     */
    private static void startTomcat() throws LifecycleException {
        tomcat = new Tomcat();
        tomcat.setPort(0);
        tomcat.setBaseDir("target/tomcat-embedded");

        File webappDir = new File("target/test-webapp");
        webappDir.mkdirs();
        Context ctx = tomcat.addContext("", webappDir.getAbsolutePath());

        setupServlets(ctx);

        tomcat.start();
        int port = tomcat.getConnector().getLocalPort();
        BASE_URL = "http://localhost:" + port;
    }

    /**
     * Регистрирует сервлеты приложения в контексте Tomcat. Настраивает маппинг URL для каждого сервлета.
     *
     * @param ctx контекст Tomcat для регистрации сервлетов
     */
    private static void setupServlets(Context ctx) {
        Tomcat.addServlet(ctx, "AuthServlet", new AuthServlet()).setAsyncSupported(true);
        ctx.addServletMappingDecoded("/api/auth/*", "AuthServlet");

        Tomcat.addServlet(ctx, "ProductServlet", new ProductServlet()).setAsyncSupported(true);
        ctx.addServletMappingDecoded("/api/products/*", "ProductServlet");

        Tomcat.addServlet(ctx, "AuditServlet", new AuditServlet()).setAsyncSupported(true);
        ctx.addServletMappingDecoded("/api/audit", "AuditServlet");

        Tomcat.addServlet(ctx, "MetricsServlet", new MetricsServlet()).setAsyncSupported(true);
        ctx.addServletMappingDecoded("/api/metrics", "MetricsServlet");
    }

    /**
     * Очищает HTTP окружение после выполнения всех тестов. Выполняет остановку Tomcat и очистку системных свойств.
     *
     * @throws LifecycleException если произошла ошибка при остановке Tomcat
     */
    @AfterAll
    static void tearDownHttp() throws LifecycleException {
        cleanupSystemProperties();
        stopTomcat();
    }

    /**
     * Очищает системные свойства, установленные для тестов.
     */
    private static void cleanupSystemProperties() {
        System.clearProperty("db.url");
        System.clearProperty("db.username");
        System.clearProperty("db.password");
        System.clearProperty("db.driver");
        System.clearProperty("liquibase.liquibaseSchema");
    }

    /**
     * Останавливает встроенный Tomcat сервер и освобождает ресурсы.
     *
     * @throws LifecycleException если произошла ошибка при остановке Tomcat
     */
    private static void stopTomcat() throws LifecycleException {
        if (tomcat != null) {
            tomcat.stop();
            tomcat.destroy();
        }
    }

    /**
     * Инициализирует HTTP клиент перед каждым тестом. Гарантирует, что каждый тест использует свежий экземпляр клиента.
     */
    @BeforeEach
    void setUpHttpClient() {
        this.httpClient = HttpClient.newHttpClient();
    }

    /**
     * Отправляет HTTP запрос и возвращает ответ. Упрощает отправку запросов в тестах, обрабатывая преобразование тела
     * ответа в строку.
     *
     * @param request подготовленный HTTP запрос
     * @return ответ сервера в виде строки
     * @throws Exception если произошла ошибка при отправке запроса или чтении ответа
     */
    protected HttpResponse<String> sendRequest(HttpRequest request) throws Exception {
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }

    /**
     * Очищает таблицу аудита в тестовой базе данных. Используется для подготовки чистого состояния между тестами.
     *
     * @throws SQLException если произошла ошибка при выполнении SQL запроса
     */
    protected void clearAuditLog() throws SQLException {
        try (Connection conn = getTestConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("DELETE FROM service.audit_log");
        }
    }

    /**
     * Выполняет аутентификацию пользователя и возвращает сессионную cookie.
     *
     * @param username имя пользователя для аутентификации
     * @param password пароль пользователя
     * @return cookie для использования в последующих запросах
     * @throws Exception если аутентификация не удалась или произошла ошибка запроса
     */
    protected String loginAndGetSession(String username, String password) throws Exception {
        LoginRequestDto loginDto = new LoginRequestDto();
        loginDto.setUsername(username);
        loginDto.setPassword(password);

        String loginJson = objectMapper.writeValueAsString(loginDto);
        HttpRequest loginRequest = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/api/auth/login"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(loginJson))
                .build();

        HttpResponse<String> loginResponse = sendRequest(loginRequest);
        assertThat(loginResponse.statusCode()).isEqualTo(200);

        return loginResponse.headers().firstValue("Set-Cookie")
                .map(cookie -> cookie.split(";")[0])
                .orElseThrow(() -> new RuntimeException("Session cookie not found"));
    }

    /**
     * Выполняет аутентификацию под учетной записью администратора.
     *
     * @return cookie администратора
     * @throws Exception если аутентификация не удалась или произошла ошибка запроса
     */
    protected String loginAsAdmin() throws Exception {
        return loginAndGetSession("admin", "adminPass");
    }

    /**
     * Выполняет аутентификацию под учетной записью обычного пользователя.
     *
     * @return cookie пользователя
     * @throws Exception если аутентификация не удалась или произошла ошибка запроса
     */
    protected String loginAsUser() throws Exception {
        return loginAndGetSession("user", "userPass");
    }

    /**
     * Создает запись в аудите через выполнение входа в систему. Используется для подготовки тестовых данных в аудите.
     *
     * @throws Exception если вход не удался или произошла ошибка запроса
     */
    protected void createAuditRecordViaLogin() throws Exception {
        loginAsAdmin();
    }
}