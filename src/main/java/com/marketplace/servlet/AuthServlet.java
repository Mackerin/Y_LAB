package com.marketplace.servlet;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.marketplace.application.port.in.AuditUseCase;
import com.marketplace.application.port.in.UserUseCase;
import com.marketplace.context.ApplicationAspectHolder;
import com.marketplace.domain.model.User;
import com.marketplace.dto.LoginRequestDto;
import com.marketplace.util.ValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

import static java.nio.charset.StandardCharsets.UTF_8;

/**
 * Сервлет для управления аутентификацией пользователей. Обеспечивает вход и выход из системы через HTTP API.
 * Эндпоинты:
 * - POST /api/auth/login — вход в систему;
 * - POST /api/auth/logout — выход из системы.
 */
@WebServlet("/api/auth/*")
public class AuthServlet extends HttpServlet {

    private UserUseCase userUseCase;
    private AuditUseCase auditUseCase;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Инициализирует сервлет, создаёт репозитории и use case-объекты.
     *
     * @throws ServletException если произошла ошибка инициализации
     */
    @Override
    public void init() throws ServletException {
        this.userUseCase = ApplicationAspectHolder.USER_SERVICE;
        this.auditUseCase = ApplicationAspectHolder.AUDIT_SERVICE;
    }

    /**
     * Обрабатывает HTTP POST запросы для операций аутентификации. Маршрутизирует запросы в зависимости от пути на
     * соответствующие методы обработки.
     *
     * @param req  объект HttpServletRequest, содержащий данные запроса
     * @param resp объект HttpServletResponse для отправки ответа клиенту
     * @throws IOException если произошла ошибка ввода-вывода при обработке запроса
     */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding(UTF_8.name());

        String pathInfo = req.getPathInfo();
        if ("/login".equals(pathInfo)) {
            handleLogin(req, resp);
        } else if ("/logout".equals(pathInfo)) {
            handleLogout(req, resp);
        } else {
            resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    /**
     * Обрабатывает запрос на вход пользователя в систему. Выполняет валидацию данных, аутентификацию, создание сессии и
     * запись аудита.
     *
     * @param req  объект HttpServletRequest с данными для входа
     * @param resp объект HttpServletResponse для отправки результата аутентификации
     * @throws IOException если произошла ошибка ввода-вывода при обработке запроса
     */
    private void handleLogin(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            LoginRequestDto dto = objectMapper.readValue(req.getInputStream(), LoginRequestDto.class);
            var violations = ValidationUtil.validate(dto);
            if (!violations.isEmpty()) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                return;
            }

            boolean success = userUseCase.login(dto.getUsername(), dto.getPassword());
            if (success) {
                User user = userUseCase.getCurrentUser();
                HttpSession session = req.getSession(true);
                session.setAttribute("user", user);
                session.setMaxInactiveInterval(30 * 60);

                auditUseCase.logLogin(user.getId(), user.getUsername());

                resp.setStatus(HttpServletResponse.SC_OK);
                objectMapper.writeValue(resp.getOutputStream(), java.util.Map.of(
                        "message", "Успешный вход",
                        "username", user.getUsername(),
                        "role", user.getRole()
                ));
            } else {
                resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                objectMapper.writeValue(resp.getOutputStream(), java.util.Map.of(
                        "error", "Неверное имя пользователя или пароль"
                ));
            }
        } catch (Exception e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Обрабатывает запрос на выход пользователя из системы. Выполняет очистку сессии, обновление состояния и запись
     * аудита выхода.
     *
     * @param req  объект HttpServletRequest с данными сессии
     * @param resp объект HttpServletResponse для отправки результата выхода
     * @throws IOException если произошла ошибка ввода-вывода при обработке запроса
     */
    private void handleLogout(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            HttpSession session = req.getSession(false);
            if (session == null || session.getAttribute("user") == null) {
                resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return;
            }

            User user = (User) session.getAttribute("user");
            userUseCase.logout();
            auditUseCase.logLogout(user.getId(), user.getUsername());

            session.invalidate();
            resp.setStatus(HttpServletResponse.SC_OK);
            objectMapper.writeValue(resp.getOutputStream(), java.util.Map.of(
                    "message", "Выход выполнен успешно"
            ));
        } catch (Exception e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }
}