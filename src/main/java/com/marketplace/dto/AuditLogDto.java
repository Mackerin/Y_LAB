package com.marketplace.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * DTO для передачи записей журнала аудита.
 */
@Getter
@Setter
public class AuditLogDto {

    private Long id;

    private Long userId;

    private String username;

    private String action;

    private String entityType;

    private Long entityId;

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