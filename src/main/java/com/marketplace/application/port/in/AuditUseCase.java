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
     * @param userId   идентификатор пользователя
     * @param username имя пользователя, выполнившего вход
     */
    void logLogin(Long userId, String username);

    /**
     * Записывает в журнал выход пользователя из системы.
     *
     * @param userId   идентификатор пользователя
     * @param username имя пользователя, выполнившего выход
     */
    void logLogout(Long userId, String username);

    /**
     * Записывает в журнал действие, связанное с товаром.
     *
     * @param userId         идентификатор пользователя
     * @param username       имя пользователя, выполнившего действие
     * @param action         тип действия (например, "PRODUCT_CREATE")
     * @param productDetails детали о товаре
     */
    void logProductAction(Long userId, String username, String action, String productDetails, Long productId);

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
}