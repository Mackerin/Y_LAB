package com.marketplace.domain.service;

import com.marketplace.application.port.in.AuditUseCase;
import com.marketplace.application.port.out.AuditRepository;
import com.marketplace.domain.model.AuditLog;

import java.util.List;

import static com.marketplace.constants.ValidationMessagesConstants.*;

/**
 * Доменный сервис для бизнес-логики ведения аудита.
 * Реализует интерфейс AuditUseCase и управляет журналом аудита.
 */
public class AuditService implements AuditUseCase {
    private final AuditRepository auditRepository;

    /**
     * Конструктор с зависимостью от репозитория аудита.
     *
     * @param auditRepository реализация репозитория аудита
     */
    public AuditService(AuditRepository auditRepository) {
        this.auditRepository = auditRepository;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void logLogin(String username) {
        validateUsername(username);
        auditRepository.save(new AuditLog(username, "LOGIN", "Пользователь выполнил вход"));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void logLogout(String username) {
        validateUsername(username);
        auditRepository.save(new AuditLog(username, "LOGOUT", "Пользователь выполнил выход"));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void logProductAction(String username, String action, String productDetails) {
        validateUsername(username);
        validateAction(action);
        validateProductDetails(productDetails);

        auditRepository.save(new AuditLog(username, action, productDetails));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<AuditLog> getAuditLogs() {
        return auditRepository.findAll();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<AuditLog> getUserAuditLogs(String username) {
        validateUsername(username);
        return auditRepository.findByUsername(username);
    }

    /**
     * Проверяет корректность имени пользователя.
     *
     * @param username имя пользователя для проверки
     * @throws IllegalArgumentException если имя пользователя пустое или null
     */
    private void validateUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException(AUDIT_USERNAME_EMPTY);
        }
    }

    /**
     * Проверяет корректность действия.
     *
     * @param action действие для проверки
     * @throws IllegalArgumentException если действие пустое или null
     */
    private void validateAction(String action) {
        if (action == null || action.trim().isEmpty()) {
            throw new IllegalArgumentException(ACTION_EMPTY);
        }
    }

    /**
     * Проверяет корректность деталей товара.
     *
     * @param productDetails детали товара для проверки
     * @throws IllegalArgumentException если детали пустые или null
     */
    private void validateProductDetails(String productDetails) {
        if (productDetails == null || productDetails.trim().isEmpty()) {
            throw new IllegalArgumentException(PRODUCT_DETAILS_EMPTY);
        }
    }
}