package com.marketplace.domain.model;

import lombok.*;

import java.time.LocalDateTime;

/**
 * Доменная сущность журнала аудита. Фиксирует действия пользователей в системе - вход, выход, операции с товарами.
 * Хранится в отдельной схеме service для изоляции от бизнес-сущностей.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class AuditLog {
    private Long id;
    private Long userId;
    private String username;
    private String action;
    private String entityType;
    private Long entityId;
    private LocalDateTime timestamp;

    /**
     * Конструктор с автоматической установкой временной метки.
     *
     * @param userId     идентификатор пользователя
     * @param username   имя пользователя
     * @param action     тип действия
     * @param entityType тип сущности
     * @param entityId   идентификатор сущности
     */
    public AuditLog(Long userId, String username, String action, String entityType, Long entityId) {
        this.userId = userId;
        this.username = username;
        this.action = action;
        this.entityType = entityType;
        this.entityId = entityId;
        this.timestamp = LocalDateTime.now();
    }

    /**
     * Создаёт копию записи аудита с новым идентификатором. Используется в репозиториях после сохранения в БД
     * для присвоения сгенерированного ID.
     *
     * @param newId новый идентификатор
     * @return копия записи с указанным ID
     */
    public AuditLog withId(Long newId) {
        AuditLog copy = new AuditLog();
        copy.setId(newId);
        copy.setUserId(this.userId);
        copy.setUsername(this.username);
        copy.setAction(this.action);
        copy.setEntityType(this.entityType);
        copy.setEntityId(this.entityId);
        copy.setTimestamp(this.timestamp);
        return copy;
    }
}