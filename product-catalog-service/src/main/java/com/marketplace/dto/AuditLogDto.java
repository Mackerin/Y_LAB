package com.marketplace.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * DTO для передачи записей журнала аудита.
 */
@Getter
@Setter
@Schema(description = "Запись в журнале аудита")
public class AuditLogDto {

    @Schema(description = "Уникальный идентификатор записи", example = "1", required = false)
    private Long id;

    @Schema(description = "ID пользователя", example = "1", required = true)
    private Long userId;

    @Schema(description = "Имя пользователя", example = "admin", required = true)
    private String username;

    @Schema(description = "Тип действия", example = "ДОБАВЛЕНИЕ_ПРОДУКТА", required = true)
    private String action;

    @Schema(description = "Тип сущности", example = "Product", required = true)
    private String entityType;

    @Schema(description = "ID сущности", example = "4", required = false)
    private Long entityId;

    @Schema(description = "Дата и время действия", example = "2025-11-28T07:49:53.422Z", required = true)
    private LocalDateTime timestamp;

    /**
     * Пустой конструктор, необходимый для Jackson.
     */
    public AuditLogDto() {
    }

    /**
     * Основной конструктор для создания записи аудита.
     *
     * @param id         идентификатор записи
     * @param userId     идентификатор пользователя
     * @param username   имя пользователя
     * @param action     тип действия
     * @param entityType тип сущности
     * @param entityId   идентификатор сущности
     * @param timestamp  временная метка
     */
    public AuditLogDto(Long id, Long userId, String username, String action,
                       String entityType, Long entityId, LocalDateTime timestamp) {
        this.id = id;
        this.userId = userId;
        this.username = username;
        this.action = action;
        this.entityType = entityType;
        this.entityId = entityId;
        this.timestamp = timestamp;
    }

    /**
     * Возвращает уникальный идентификатор записи аудита.
     *
     * @return идентификатор записи
     */
    public Long getId() {
        return id;
    }

    /**
     * Возвращает идентификатор пользователя, выполнившего действие.
     *
     * @return идентификатор пользователя
     */
    public Long getUserId() {
        return userId;
    }

    /**
     * Возвращает имя пользователя, выполнившего действие.
     *
     * @return имя пользователя
     */
    public String getUsername() {
        return username;
    }

    /**
     * Возвращает тип выполненного действия.
     *
     * @return тип действия
     */
    public String getAction() {
        return action;
    }

    /**
     * Возвращает тип сущности, над которой было выполнено действие.
     *
     * @return тип сущности
     */
    public String getEntityType() {
        return entityType;
    }

    /**
     * Возвращает идентификатор сущности, над которой было выполнено действие.
     *
     * @return идентификатор сущности
     */
    public Long getEntityId() {
        return entityId;
    }

    /**
     * Возвращает дату и время выполнения действия.
     *
     * @return временная метка действия
     */
    public LocalDateTime getTimestamp() {
        return timestamp;
    }
}