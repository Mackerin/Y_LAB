package com.marketplace.adapter.out;

import com.marketplace.application.port.out.AuditRepository;
import com.marketplace.domain.model.AuditLog;

import java.util.*;
import java.util.stream.Collectors;

/**
 * In-memory реализация репозитория аудита.
 * Хранит записи в памяти и реализует базовые операции CRUD.
 */
public class InMemoryAuditRepository implements AuditRepository {
    private final List<AuditLog> auditLogs = new ArrayList<>();
    private Long nextId = 1L;

    /**
     * Загружает записи аудита из внешнего источника.
     *
     * @param auditLogs список записей для загрузки
     */
    public void loadAuditLogs(List<AuditLog> auditLogs) {
        this.auditLogs.clear();
        this.auditLogs.addAll(auditLogs);

        Long maxId = auditLogs.stream()
                .map(AuditLog::getId)
                .filter(Objects::nonNull)
                .max(Long::compareTo)
                .orElse(0L);
        nextId = maxId + 1;
    }

    /**
     * Возвращает все записи аудита для сохранения.
     *
     * @return копия списка всех записей
     */
    public List<AuditLog> getAllAuditLogsForPersistence() {
        return new ArrayList<>(auditLogs);
    }

    /**
     * Сохраняет новую запись аудита.
     *
     * @param auditLog запись для сохранения
     * @return сохранённая запись с присвоенным ID
     */
    @Override
    public AuditLog save(AuditLog auditLog) {
        auditLog.setId(nextId++);
        auditLogs.add(auditLog);
        return auditLog;
    }

    /**
     * Возвращает все записи аудита.
     *
     * @return копия списка всех записей
     */
    @Override
    public List<AuditLog> findAll() {
        return new ArrayList<>(auditLogs);
    }

    /**
     * Возвращает все записи аудита для указанного пользователя.
     *
     * @param username имя пользователя
     * @return список записей аудита
     */
    @Override
    public List<AuditLog> findByUsername(String username) {
        if (username == null) {
            return new ArrayList<>();
        }
        return auditLogs.stream()
                .filter(log -> username.equals(log.getUsername()))
                .collect(Collectors.toList());
    }
}