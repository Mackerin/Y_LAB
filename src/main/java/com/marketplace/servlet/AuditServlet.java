package com.marketplace.servlet;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.marketplace.application.port.in.AuditUseCase;
import com.marketplace.context.ApplicationAspectHolder;
import com.marketplace.domain.model.AuditLog;
import com.marketplace.dto.AuditLogDto;
import com.marketplace.mapper.AuditLogMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

import static java.nio.charset.StandardCharsets.UTF_8;

/**
 * Сервлет для обработки HTTP-запросов, связанных с аудитом действий пользователей. Предоставляет REST API для получения
 * записей журнала аудита.
 */
@WebServlet("/api/audit")
public class AuditServlet extends HttpServlet {

    private AuditUseCase auditUseCase;
    private final ObjectMapper objectMapper = new ObjectMapper()
            .findAndRegisterModules()
            .configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);

    /**
     * Инициализирует сервлет, получая экземпляр сервиса аудита из контекста приложения. Вызывается контейнером сервлетов
     * при создании экземпляра сервлета.
     *
     * @throws ServletException если произошла ошибка при инициализации сервлета
     */
    @Override
    public void init() throws ServletException {
        this.auditUseCase = ApplicationAspectHolder.AUDIT_SERVICE;
    }

    /**
     * Обрабатывает HTTP GET запросы для получения списка записей аудита. Возвращает все записи журнала аудита в формате
     * JSON.
     *
     * @param req  объект HttpServletRequest, содержащий данные запроса
     * @param resp объект HttpServletResponse для отправки ответа клиенту
     * @throws IOException если произошла ошибка ввода-вывода при обработке запроса
     */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding(UTF_8.name());

        try {
            List<AuditLog> logs = auditUseCase.getAuditLogs();

            List<AuditLogDto> dtos = logs.stream()
                    .map(AuditLogMapper.INSTANCE::toDto)
                    .collect(Collectors.toList());

            objectMapper.writeValue(resp.getOutputStream(), dtos);
            resp.setStatus(HttpServletResponse.SC_OK);
        } catch (Exception e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            objectMapper.writeValue(resp.getOutputStream(),
                    java.util.Map.of("error", "Не удалось получить аудит"));
        }
    }
}
