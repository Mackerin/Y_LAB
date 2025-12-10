package com.marketplace.controller;

import com.marketplace.domain.model.AuditLog;
import com.marketplace.service.AuditService;
import com.marketplace.service.UserService;
import com.marketplace.dto.AuditLogDto;
import com.marketplace.mapper.AuditLogMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Контроллер для просмотра журнала аудита. Предоставляет REST-эндпоинты для получения записей аудита с защитой по роли.
 */
@RestController
@RequestMapping("/api/audit")
@Tag(name = "Аудит", description = "Просмотр записей аудита системы (только для админа)")
public class AuditController {

    private final AuditService auditService;
    private final AuditLogMapper auditLogMapper;
    private final UserService userService;

    /**
     * Конструктор контроллера аудита с внедрением зависимостей через Spring.
     *
     * @param auditService   сервис для чтения записей аудита из хранилища
     * @param auditLogMapper маппер для преобразования {@link AuditLog} в {@link AuditLogDto}
     * @param userService    сервис для проверки, является ли текущий пользователь администратором
     */
    @Autowired
    public AuditController(AuditService auditService, AuditLogMapper auditLogMapper, UserService userService) {
        this.auditService = auditService;
        this.auditLogMapper = auditLogMapper;
        this.userService = userService;
    }

    /**
     * Возвращает все записи аудита из системы. Перед извлечением данных выполняется проверка прав - только администраторы
     * могут получить журнал. В случае отсутствия прав возвращается статус 403 Forbidden.
     *
     * @return список всех записей аудита в формате DTO
     */
    @GetMapping
    @Operation(
            summary = "Получить все записи аудита",
            description = "Возвращает полный список записей аудита из системы."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Список записей аудита успешно получен"),
            @ApiResponse(responseCode = "403", description = "Доступ запрещён: требуется роль администратора"),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера")
    })
    public ResponseEntity<List<AuditLogDto>> getAllAuditLogs() {
        if (!userService.isAdmin()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .build();
        }
        List<AuditLog> logs = auditService.getAuditLogs();
        List<AuditLogDto> dtos = logs.stream()
                .map(auditLogMapper::toDto)
                .toList();
        return ResponseEntity.ok(dtos);
    }

    /**
     * Возвращает записи аудита, связанные с указанным пользователем. Выполняет валидацию входного ID и проверку прав
     * доступа (только админ). При некорректном ID выбрасывает {@link IllegalArgumentException}, оборачиваемый в
     * 400 Bad Request.
     *
     * @param userId идентификатор пользователя, по которому фильтруются записи аудита ( > 0)
     * @return список записей аудита для заданного пользователя
     * @throws IllegalArgumentException если userId <= 0 или отсутствует в системе
     */
    @GetMapping("/user/{userId}")
    @Operation(
            summary = "Получить записи аудита по ID пользователя",
            description = "Возвращает все записи аудита, связанные с указанным пользователем."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Записи аудита найдены и возвращены"),
            @ApiResponse(responseCode = "400", description = "Некорректный идентификатор пользователя"),
            @ApiResponse(responseCode = "403", description = "Доступ запрещён: требуется роль администратора"),
            @ApiResponse(responseCode = "500", description = "Внутренняя ошибка сервера")
    })
    public ResponseEntity<List<AuditLogDto>> getAuditLogsByUser(
            @Parameter(
                    description = "Уникальный идентификатор пользователя",
                    example = "1",
                    required = true
            )
            @PathVariable Long userId) {
        if (!userService.isAdmin()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        try {
            List<AuditLog> logs = auditService.getUserAuditLogs(userId);
            List<AuditLogDto> dtos = logs.stream()
                    .map(auditLogMapper::toDto)
                    .toList();
            return ResponseEntity.ok(dtos);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}