package com.marketplace.application.port.in;

import com.marketplace.domain.model.AuditLog;

import java.util.List;

/**
 * Входной порт, определяющий варианты использования для ведения журнала аудита.
 */
public interface AuditUseCase {

    /**
     * Записывает в журнал вход пользователя в систему.
     *
     * @param username имя пользователя, выполнившего вход
     */
    void logLogin(String username);

    /**
     * Записывает в журнал выход пользователя из системы.
     *
     * @param username имя пользователя, выполнившего выход
     */
    void logLogout(String username);

    /**
     * Записывает в журнал действие, связанное с товаром.
     *
     * @param username       имя пользователя, выполнившего действие
     * @param action         тип действия
     * @param productDetails детали о товаре
     */
    void logProductAction(String username, String action, String productDetails);

    /**
     * Получает все записи журнала аудита.
     *
     * @return список всех записей аудита
     */
    List<AuditLog> getAuditLogs();

    /**
     * Получает записи журнала аудита для указанного пользователя.
     *
     * @param username имя пользователя для фильтрации
     * @return список записей аудита пользователя
     */
    List<AuditLog> getUserAuditLogs(String username);
}