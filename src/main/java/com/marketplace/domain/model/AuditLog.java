package com.marketplace.domain.model;

import lombok.*;

import java.time.LocalDateTime;

/**
 * Доменная сущность, представляющая запись аудита.
 * Отслеживает действия пользователей и системные события для обеспечения безопасности и мониторинга.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class AuditLog {
    private Long id;
    private String username;
    private String action;
    private String details;
    private LocalDateTime timestamp;

    /**
     * Конструктор записи аудита с указанными деталями.
     *
     * @param username имя пользователя, выполнившего действие
     * @param action   выполненное действие
     * @param details  дополнительные детали о действии
     */
    public AuditLog(String username, String action, String details) {
        this.username = username;
        this.action = action;
        this.details = details;
        this.timestamp = LocalDateTime.now();
    }
}