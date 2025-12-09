package com.marketplace.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * DTO для передачи записей журнала аудита.
 */
@Getter
@Setter
@ApiModel(description = "Запись в журнале аудита")
public class AuditLogDto {

    @ApiModelProperty(value = "Уникальный идентификатор записи", example = "1", required = false)
    private Long id;

    @ApiModelProperty(value = "ID пользователя", example = "1", required = true)
    private Long userId;

    @ApiModelProperty(value = "Имя пользователя", example = "admin", required = true)
    private String username;

    @ApiModelProperty(value = "Тип действия", example = "ДОБАВЛЕНИЕ_ПРОДУКТА", required = true)
    private String action;

    @ApiModelProperty(value = "Тип сущности", example = "Product", required = true)
    private String entityType;

    @ApiModelProperty(value = "ID сущности", example = "4", required = false)
    private Long entityId;

    @ApiModelProperty(value = "Дата и время действия", example = "2025-11-28T07:49:53.422Z", required = true)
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