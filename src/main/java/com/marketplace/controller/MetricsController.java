package com.marketplace.controller;

import com.marketplace.domain.service.ProductService;
import com.marketplace.domain.service.UserService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiResponse;
import io.swagger.annotations.ApiResponses;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Контроллер для предоставления метрик системы. Предоставляет информацию о производительности, использовании кэша и
 * статистике запросов.
 */
@RestController
@RequestMapping("/api/metrics")
@Api(value = "Системные метрики", tags = "Метрики", description = "Получение статистики по приложению (только для админа)")
public class MetricsController {

    private final ProductService productService;
    private final UserService userService;

    /**
     * Конструктор контроллера системных метрик с внедрением зависимостей через Spring.
     *
     * @param productService сервис для получения технической статистики
     * @param userService    сервис для проверки прав доступа
     */
    @Autowired
    public MetricsController(ProductService productService, UserService userService) {
        this.productService = productService;
        this.userService = userService;

    }

    /**
     * Возвращает мапу системных метрик, сформированную сервисом. Перед возвратом выполняется проверка прав доступа -
     * только администраторы могут получить данные. В случае отсутствия прав возвращается статус 403 Forbidden.
     *
     * @return мапа с ключами: "totalProducts", "cacheHits", "cacheMisses", "averageResponseTimeMs" и др.
     */
    @GetMapping
    @ApiOperation(
            value = "Получение системных метрик",
            notes = "Возвращает техническую информацию: количество товаров, статистику запросов, использование кэша, " +
                    "производительность. "
    )
    @ApiResponses({
            @ApiResponse(code = 200, message = "Метрики успешно получены"),
            @ApiResponse(code = 403, message = "Доступ запрещён: требуется роль администратора"),
            @ApiResponse(code = 500, message = "Внутренняя ошибка сервера")
    })
    public ResponseEntity<Map<String, Object>> getMetrics() {
        if (!userService.isAdmin()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Доступ разрешён только администраторам"));
        }
        Map<String, Object> metrics = productService.getSystemMetrics();
        return ResponseEntity.ok(metrics);
    }
}