package com.marketplace.application.port.in;

import com.marketplace.domain.model.AuditLog;

import java.util.List;

/**
 * Входной порт, определяющий варианты использования для ведения журнала аудита.
 */
public interface AuditUseCase {

    /**
     * Получает все записи журнала аудита.
     *
     * @return список всех записей аудита
     */
    List<AuditLog> getAuditLogs();

    /**
     * Получает записи журнала аудита для указанного пользователя по его идентификатору.
     *
     * @param userId идентификатор пользователя для фильтрации
     * @return список записей аудита пользователя
     */
    List<AuditLog> getUserAuditLogs(Long userId);

    /**
     * Сохраняет запись аудита.
     *
     * @param auditLog запись журнала аудита для сохранения
     */
    void saveAuditLog(AuditLog auditLog);
}