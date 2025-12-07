package com.marketplace.service;

import com.marketplace.application.port.in.AuditUseCase;
import com.marketplace.application.port.out.AuditRepository;
import com.marketplace.domain.model.AuditLog;
import com.marketplace.logging.annotation.LogExecutionTime;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.marketplace.constants.ValidationMessagesConstants.AUDIT_USER_ID_NULL;

/**
 * Сервис для управления журналом аудита. Обеспечивает запись и извлечение событий аудита из хранилища. Все методы
 * записи помечены аннотацией {@link LogExecutionTime} для мониторинга производительности.
 */
@Service
@Transactional
public class AuditService implements AuditUseCase {

    private final AuditRepository auditRepository;

    /**
     * Конструктор сервиса аудита с внедрением зависимости через Spring.
     *
     * @param auditRepository репозиторий для доступа к данным журнала аудита
     */
    @Autowired
    public AuditService(AuditRepository auditRepository) {
        this.auditRepository = auditRepository;
    }

    /**
     * Возвращает все записи журнала аудита.
     *
     * @return список всех записей аудита
     */
    @LogExecutionTime
    @Override
    public List<AuditLog> getAuditLogs() {
        return auditRepository.findAll();
    }

    /**
     * Возвращает записи аудита, связанные с указанным пользователем.
     *
     * @param userId идентификатор пользователя
     * @return список записей аудита для данного пользователя
     * @throws IllegalArgumentException если userId равен null
     */
    @LogExecutionTime
    @Override
    public List<AuditLog> getUserAuditLogs(Long userId) {
        validateUserId(userId);
        return auditRepository.findByUserId(userId);
    }

    /**
     * Сохраняет запись аудита, полученную из аспекта. Используется внутренними механизмами аудита и не предназначен для
     * прямого вызова извне.
     *
     * @param auditLog запись журнала аудита для сохранения
     */
    @LogExecutionTime
    public void saveAuditLog(AuditLog auditLog) {
        auditRepository.save(auditLog);
    }

    /**
     * Валидирует идентификатор пользователя.
     *
     * @param userId идентификатор пользователя
     * @throws IllegalArgumentException если userId равен null
     */
    private void validateUserId(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException(AUDIT_USER_ID_NULL);
        }
    }
}