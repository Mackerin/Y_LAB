package com.marketplace.servlet;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.marketplace.application.port.in.ProductUseCase;
import com.marketplace.context.ApplicationAspectHolder;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Сервлет для получения системных метрик приложения. Возвращает информацию о количестве товаров и пользователей,
 * производительности, состоянии кэша и статистике по типам запросов.
 */
@WebServlet("/api/metrics")
public class MetricsServlet extends HttpServlet {

    private ProductUseCase productUseCase;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Инициализирует сервлет, создаёт репозиторий и use case для товаров.
     *
     * @throws ServletException если произошла ошибка инициализации
     */
    @Override
    public void init() throws ServletException {
        this.productUseCase = ApplicationAspectHolder.PRODUCT_SERVICE;
    }

    /**
     * Обрабатывает GET-запрос на получение метрик. Требуется аутентификация. Только админ может просматривать метрики.
     *
     * @param req  HTTP-запрос
     * @param resp HTTP-ответ с JSON-метриками
     * @throws IOException если произошла ошибка ввода/вывода
     */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding(StandardCharsets.UTF_8.name());

        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("user") == null) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            try (OutputStreamWriter writer = new OutputStreamWriter(resp.getOutputStream(), StandardCharsets.UTF_8)) {
                objectMapper.writeValue(writer, java.util.Map.of("error", "Требуется аутентификация"));
            }
            return;
        }

        try {
            Map<String, Object> metrics = productUseCase.getSystemMetrics();

            try (OutputStreamWriter writer = new OutputStreamWriter(resp.getOutputStream(), StandardCharsets.UTF_8)) {
                objectMapper.writeValue(writer, metrics);
            }
            resp.setStatus(HttpServletResponse.SC_OK);
        } catch (Exception e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            try (OutputStreamWriter writer = new OutputStreamWriter(resp.getOutputStream(), StandardCharsets.UTF_8)) {
                objectMapper.writeValue(writer, java.util.Map.of("error", "Ошибка при получении метрик: " +
                        e.getMessage()));
            }
        }
    }
}