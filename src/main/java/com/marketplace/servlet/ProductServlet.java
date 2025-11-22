package com.marketplace.servlet;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.marketplace.application.port.in.ProductUseCase;
import com.marketplace.application.port.in.UserUseCase;
import com.marketplace.application.port.in.AuditUseCase;
import com.marketplace.context.ApplicationAspectHolder;
import com.marketplace.domain.model.Product;
import com.marketplace.domain.model.User;
import com.marketplace.dto.ProductDto;
import com.marketplace.mapper.ProductMapper;
import com.marketplace.util.ValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.util.List;
import java.util.stream.Collectors;

import static java.nio.charset.StandardCharsets.UTF_8;

/**
 * Сервлет для управления каталогом товаров через HTTP API. Поддерживает операции создания, чтения, обновления, удаления,
 * поиска и фильтрации товаров. Все запросы и ответы сериализуются в/из JSON с использованием Jackson.
 * Эндпоинты:
 * - POST /api/products — создать товар;
 * - GET /api/products — получить все товары;
 * - GET /api/products/{id} — получить товар по ID;
 * - GET /api/products/search?keyword=... — поиск по ключевому слову;
 * - GET /api/products/filter?brand=... — фильтрация по бренду;
 * - GET /api/products/filter?category=... — фильтрация по категории;
 * - PUT /api/products/{id} — обновить товар;
 * - DELETE /api/products/{id} — удалить товар.
 */
@WebServlet("/api/products/*")
public class ProductServlet extends HttpServlet {

    private ProductUseCase productUseCase;
    private UserUseCase userUseCase;
    private AuditUseCase auditUseCase;
    private final ObjectMapper objectMapper = new ObjectMapper()
            .findAndRegisterModules()
            .configure(com.fasterxml.jackson.core.JsonGenerator.Feature.AUTO_CLOSE_TARGET, false)
            .configure(com.fasterxml.jackson.core.JsonParser.Feature.ALLOW_COMMENTS, true);
    private final ProductMapper mapper = ProductMapper.INSTANCE;

    /**
     * Инициализирует сервлет, получая экземпляры сервисов из контекста приложения. Вызывается контейнером сервлетов при
     * создании экземпляра сервлета.
     *
     * @throws ServletException если произошла ошибка при инициализации сервлета
     */
    @Override
    public void init() throws ServletException {
        this.productUseCase = ApplicationAspectHolder.PRODUCT_SERVICE;
        this.userUseCase = ApplicationAspectHolder.USER_SERVICE;
        this.auditUseCase = ApplicationAspectHolder.AUDIT_SERVICE;
    }

    /**
     * Обрабатывает HTTP POST запросы для создания нового товара. Требует аутентификации пользователя и валидирует
     * входные данные.
     *
     * @param req  объект HttpServletRequest, содержащий данные нового товара
     * @param resp объект HttpServletResponse для отправки результата операции
     * @throws IOException если произошла ошибка ввода-вывода при обработке запроса
     */
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding(UTF_8.name());
        req.setCharacterEncoding(UTF_8.name());

        if (!isAuthenticated(req, resp)) return;

        try {
            ProductDto dto = objectMapper.readValue(
                    new InputStreamReader(req.getInputStream(), UTF_8),
                    ProductDto.class
            );

            var violations = ValidationUtil.validate(dto);
            if (!violations.isEmpty()) {
                sendValidationError(resp, violations);
                return;
            }

            Product product = mapper.toEntity(dto);
            User currentUser = getCurrentUser(req);

            Product saved = productUseCase.addProduct(product);

            auditUseCase.logProductAction(
                    currentUser.getId(),
                    currentUser.getUsername(),
                    "ДОБАВЛЕНИЕ_ТОВАРА",
                    "Добавлен товар: " + saved.getName(),
                    saved.getId()
            );

            resp.setStatus(HttpServletResponse.SC_CREATED);
            writeJson(resp, mapper.toDto(saved));
        } catch (Exception e) {
            handleException(resp, e);
        }
    }

    /**
     * Обрабатывает HTTP GET запросы для получения информации о товарах. Поддерживает различные варианты запросов -
     * получение всех товаров, по ID, поиск и фильтрацию.
     *
     * @param req  объект HttpServletRequest с параметрами запроса
     * @param resp объект HttpServletResponse для отправки результата
     * @throws IOException если произошла ошибка ввода-вывода при обработке запроса
     */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding(UTF_8.name());

        String pathInfo = req.getPathInfo();
        if (pathInfo == null || "/".equals(pathInfo)) {
            List<Product> products = productUseCase.getAllProducts();
            List<ProductDto> dtos = products.stream().map(mapper::toDto).toList();
            writeJson(resp, dtos);
            return;
        }

        String[] parts = pathInfo.trim().split("/");
        if (parts.length == 2 && "search".equals(parts[1])) {
            handleSearch(req, resp);
            return;
        }
        if (parts.length == 2 && "filter".equals(parts[1])) {
            String brand = req.getParameter("brand");
            if (brand != null) {
                handleFilterByBrand(req, resp, brand);
                return;
            }
            String categoryIdParam = req.getParameter("category");
            if (categoryIdParam != null) {
                handleFilterByCategory(req, resp, categoryIdParam);
                return;
            }
        }
        if (parts.length == 2 && !parts[1].isEmpty()) {
            try {
                Long id = Long.parseLong(parts[1]);
                Product product = productUseCase.getProductById(id);
                writeJson(resp, mapper.toDto(product));
                return;
            } catch (NumberFormatException ignored) {
            } catch (IllegalArgumentException e) {
                resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
        }

        resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
    }

    /**
     * Обрабатывает HTTP PUT запросы для обновления существующего товара. Требует аутентификации, и проверяет
     * соответствие ID в пути и теле запроса.
     *
     * @param req  объект HttpServletRequest с данными для обновления
     * @param resp объект HttpServletResponse для отправки результата
     * @throws IOException если произошла ошибка ввода-вывода при обработке запроса
     */
    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding(UTF_8.name());
        req.setCharacterEncoding(UTF_8.name());

        if (!isAuthenticated(req, resp)) return;

        String pathInfo = req.getPathInfo();
        if (pathInfo == null || !pathInfo.matches("/\\d+")) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        try {
            Long id = Long.parseLong(pathInfo.substring(1));
            ProductDto dto = objectMapper.readValue(
                    new InputStreamReader(req.getInputStream(), UTF_8),
                    ProductDto.class
            );

            if (dto.getId() != null && !dto.getId().equals(id)) {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                return;
            }

            var violations = ValidationUtil.validate(dto);
            if (!violations.isEmpty()) {
                sendValidationError(resp, violations);
                return;
            }

            Product product = mapper.toEntity(dto);
            product.setId(id);

            boolean updated = productUseCase.updateProduct(product);
            if (updated) {
                Product updatedProduct = productUseCase.getProductById(id);
                User currentUser = getCurrentUser(req);
                auditUseCase.logProductAction(
                        currentUser.getId(),
                        currentUser.getUsername(),
                        "ОБНОВЛЕНИЕ_ТОВАРА",
                        "Обновлён товар: " + updatedProduct.getName(),
                        updatedProduct.getId()
                );
                writeJson(resp, mapper.toDto(updatedProduct));
            } else {
                resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (Exception e) {
            handleException(resp, e);
        }
    }

    /**
     * Обрабатывает HTTP DELETE запросы для удаления товара. Требует аутентификации пользователя.
     *
     * @param req  объект HttpServletRequest с ID товара для удаления
     * @param resp объект HttpServletResponse для отправки результата
     * @throws IOException если произошла ошибка ввода-вывода при обработке запроса
     */
    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding(UTF_8.name());

        if (!isAuthenticated(req, resp)) return;

        String pathInfo = req.getPathInfo();
        if (pathInfo == null || !pathInfo.matches("/\\d+")) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        try {
            Long id = Long.parseLong(pathInfo.substring(1));
            boolean deleted = productUseCase.deleteProduct(id);
            if (deleted) {
                User currentUser = getCurrentUser(req);
                auditUseCase.logProductAction(
                        currentUser.getId(),
                        currentUser.getUsername(),
                        "УДАЛЕНИЕ_ТОВАРА",
                        "Удалён товар с ID: " + id,
                        id
                );
                resp.setStatus(HttpServletResponse.SC_NO_CONTENT);
            } else {
                resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
            }
        } catch (Exception e) {
            handleException(resp, e);
        }
    }

    /**
     * Выполняет сериализацию объекта в JSON и записывает его в выходной поток ответа. Гарантирует корректную работу с
     * UTF-8 кодировкой.
     *
     * @param resp объект HttpServletResponse для записи ответа
     * @param data объект для сериализации в JSON
     * @throws IOException если произошла ошибка ввода-вывода при записи
     */
    private void writeJson(HttpServletResponse resp, Object data) throws IOException {
        try (OutputStreamWriter writer = new OutputStreamWriter(resp.getOutputStream(), UTF_8)) {
            objectMapper.writeValue(writer, data);
        }
    }

    /**
     * Проверяет аутентификацию пользователя по наличию активной сессии.
     *
     * @param req  объект HttpServletRequest для проверки сессии
     * @param resp объект HttpServletResponse для отправки ошибки аутентификации
     * @return true если пользователь аутентифицирован, false в противном случае
     * @throws IOException если произошла ошибка при отправке ответа
     */
    private boolean isAuthenticated(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("user") == null) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return false;
        }
        return true;
    }

    /**
     * Получает текущего аутентифицированного пользователя из сессии.
     *
     * @param req объект HttpServletRequest с сессией пользователя
     * @return объект User текущего аутентифицированного пользователя
     */
    private User getCurrentUser(HttpServletRequest req) {
        return (User) req.getSession().getAttribute("user");
    }

    /**
     * Отправляет ответ с ошибками валидации в формате JSON.
     *
     * @param resp       объект HttpServletResponse для отправки ошибки
     * @param violations набор нарушений валидации
     * @throws IOException если произошла ошибка при отправке ответа
     */
    private <T> void sendValidationError(
            HttpServletResponse resp,
            java.util.Set<jakarta.validation.ConstraintViolation<T>> violations
    ) throws IOException {
        resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        String errors = violations.stream()
                .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                .collect(Collectors.joining("; "));
        writeJson(resp, java.util.Map.of("errors", errors));
    }

    /**
     * Обрабатывает запрос поиска товаров по ключевому слову.
     *
     * @param req  объект HttpServletRequest с параметром keyword
     * @param resp объект HttpServletResponse для отправки результатов
     * @throws IOException если произошла ошибка при обработке запроса
     */
    private void handleSearch(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String keyword = req.getParameter("keyword");
        if (keyword == null || keyword.trim().isEmpty()) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        List<Product> products = productUseCase.searchProducts(keyword);
        List<ProductDto> dtos = products.stream().map(mapper::toDto).toList();
        writeJson(resp, dtos);
    }

    /**
     * Обрабатывает запрос фильтрации товаров по бренду.
     *
     * @param req   объект HttpServletRequest с параметром brand
     * @param resp  объект HttpServletResponse для отправки результатов
     * @param brand название бренда для фильтрации
     * @throws IOException если произошла ошибка при обработке запроса
     */
    private void handleFilterByBrand(HttpServletRequest req, HttpServletResponse resp, String brand) throws IOException {
        if (brand.trim().isEmpty()) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }
        List<Product> products = productUseCase.findByBrand(brand);
        List<ProductDto> dtos = products.stream().map(mapper::toDto).toList();
        writeJson(resp, dtos);
    }

    /**
     * Обрабатывает запрос фильтрации товаров по категории.
     *
     * @param req             объект HttpServletRequest с параметром category
     * @param resp            объект HttpServletResponse для отправки результатов
     * @param categoryIdParam строковый параметр ID категории
     * @throws IOException если произошла ошибка при обработке запроса
     */
    private void handleFilterByCategory(HttpServletRequest req, HttpServletResponse resp, String categoryIdParam)
            throws IOException {
        try {
            Long categoryId = Long.parseLong(categoryIdParam);
            List<Product> products = productUseCase.findByCategoryId(categoryId);
            List<ProductDto> dtos = products.stream().map(mapper::toDto).toList();
            writeJson(resp, dtos);
        } catch (NumberFormatException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        }
    }

    /**
     * Обрабатывает исключения, возникающие при выполнении операций. Логирует ошибку и устанавливает соответствующий
     * статус ответа.
     *
     * @param resp объект HttpServletResponse для установки статуса ошибки
     * @param e    исключение, которое произошло
     */
    private void handleException(HttpServletResponse resp, Exception e) {
        e.printStackTrace();
        resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
    }

    /**
     * Вызывается при уничтожении сервлета контейнером.
     */
    @Override
    public void destroy() {
    }
}