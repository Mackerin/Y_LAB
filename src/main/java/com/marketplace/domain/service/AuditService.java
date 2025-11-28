package com.marketplace.domain.service;

import com.marketplace.annotation.LogExecutionTime;
import com.marketplace.application.port.in.AuditUseCase;
import com.marketplace.application.port.out.AuditRepository;
import com.marketplace.domain.model.AuditLog;

import java.util.List;

import static com.marketplace.constants.ValidationMessagesConstants.*;

/**
 * Сервис аудита для ведения журнала действий пользователей. Обеспечивает запись событий входа, выхода и операций
 * с товарами в журнал аудита, с обязательной валидацией входных данных.
 */
public class AuditService implements AuditUseCase {
    private final AuditRepository auditRepository;

    /**
     * Конструктор сервиса аудита с заданным репозиторием.
     *
     * @param auditRepository репозиторий для сохранения и получения записей аудита
     */
    public AuditService(AuditRepository auditRepository) {
        this.auditRepository = auditRepository;
    }

    /**
     * Регистрирует событие входа пользователя в систему.
     *
     * @param userId   идентификатор пользователя
     * @param username имя пользователя
     * @throws IllegalArgumentException если userId равен null или username пуст
     */
    @LogExecutionTime
    @Override
    public void logLogin(Long userId, String username) {
        validateUserId(userId);
        validateUsername(username);
        auditRepository.save(new AuditLog(userId, username, "LOGIN", "User", userId));
    }

    /**
     * Регистрирует событие выхода пользователя из системы.
     *
     * @param userId   идентификатор пользователя
     * @param username имя пользователя
     * @throws IllegalArgumentException если userId равен null или username пуст
     */
    @LogExecutionTime
    @Override
    public void logLogout(Long userId, String username) {
        validateUserId(userId);
        validateUsername(username);
        auditRepository.save(new AuditLog(userId, username, "LOGOUT", "User", userId));
    }

    /**
     * Регистрирует действие пользователя, связанное с товаром.
     *
     * @param userId         идентификатор пользователя
     * @param username       имя пользователя
     * @param action         тип действия (например, "ДОБАВЛЕНИЕ_ТОВАРА")
     * @param productDetails дополнительные детали
     * @param productId      идентификатор товара
     * @throws IllegalArgumentException если любой из параметров недопустим
     */
    @LogExecutionTime
    @Override
    public void logProductAction(Long userId, String username, String action, String productDetails, Long productId) {
        validateUserId(userId);
        validateUsername(username);
        validateAction(action);
        auditRepository.save(new AuditLog(userId, username, action, "Product", productId));
    }

    /**
     * Получает все записи журнала аудита.
     *
     * @return список всех записей аудита
     */
    @LogExecutionTime
    @Override
    public List<AuditLog> getAuditLogs() {
        return auditRepository.findAll();
    }

    /**
     * Получает записи журнала аудита для указанного пользователя.
     *
     * @param userId идентификатор пользователя
     * @return список записей аудита пользователя
     * @throws IllegalArgumentException если userId равен null
     */
    @LogExecutionTime
    @Override
    public List<AuditLog> getUserAuditLogs(Long userId) {
        validateUserId(userId);
        return auditRepository.findByUserId(userId);
    }

    /**
     * Проверяет, что идентификатор пользователя не равен null.
     *
     * @param userId идентификатор для проверки
     * @throws IllegalArgumentException если userId равен null
     */
    private void validateUserId(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException(AUDIT_USER_ID_NULL);
        }
    }

    /**
     * Проверяет, что имя пользователя не пустое и не null.
     *
     * @param username имя для проверки
     * @throws IllegalArgumentException если username пуст или null
     */
    private void validateUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException(AUDIT_USERNAME_EMPTY);
        }
    }

    /**
     * Проверяет, что действие не пустое и не null.
     *
     * @param action действие для проверки
     * @throws IllegalArgumentException если action пуст или null
     */
    private void validateAction(String action) {
        if (action == null || action.trim().isEmpty()) {
            throw new IllegalArgumentException(ACTION_EMPTY);
        }
    }
}