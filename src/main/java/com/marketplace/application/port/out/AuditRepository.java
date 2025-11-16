package com.marketplace.application.port.out;

import com.marketplace.domain.model.AuditLog;

import java.util.List;

/**
 * Выходной порт для операций сохранения журнала аудита.
 * Определяет контракт для доступа к данным журнала аудита.
 */
public interface AuditRepository {

    /**
     * Сохраняет запись журнала аудита в хранилище.
     *
     * @param auditLog запись журнала аудита для сохранения
     * @return сохранённая запись журнала аудита
     */
    AuditLog save(AuditLog auditLog);

    /**
     * Получает все записи журнала аудита.
     *
     * @return список всех записей журнала аудита
     */
    List<AuditLog> findAll();

    /**
     * Получает записи журнала аудита для указанного пользователя по его идентификатору.
     *
     * @param userId идентификатор пользователя
     * @return список записей журнала аудита, относящихся к пользователю
     */
    List<AuditLog> findByUserId(Long userId);

    /**
     * Получает записи журнала аудита для указанного пользователя по его имени.
     *
     * @param username имя пользователя для фильтрации
     * @return список записей журнала аудита пользователя
     */
    List<AuditLog> findByUsername(String username);
}