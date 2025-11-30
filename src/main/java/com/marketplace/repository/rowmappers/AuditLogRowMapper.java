package com.marketplace.repository.rowmappers;

import com.marketplace.domain.model.AuditLog;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;

/**
 * Утилита для маппинга {@link AuditLog} из {@link ResultSet}.
 */
@Component
public class AuditLogRowMapper implements RowMapper<AuditLog> {

    /**
     * Публичный конструктор для Spring DI.
     */
    public AuditLogRowMapper() {
    }

    /**
     * Преобразует текущую строку {@link ResultSet} в объект {@link AuditLog}.
     *
     * @param rs     результат выполнения SQL-запроса
     * @param rowNum номер строки (для совместимости)
     * @return объект {@link AuditLog} с данными из ResultSet
     * @throws SQLException ошибка при чтении данных из ResultSet
     */
    @Override
    public AuditLog mapRow(ResultSet rs, int rowNum) throws SQLException {
        Long id = rs.getLong("id");
        Long userId = rs.getLong("user_id");
        String username = rs.getString("username");
        String action = rs.getString("action");
        String entityType = rs.getString("entity_type");
        Long entityId = rs.getLong("entity_id");
        LocalDateTime timestamp = rs.getTimestamp("timestamp") != null
                ? rs.getTimestamp("timestamp").toLocalDateTime()
                : null;

        AuditLog auditLog = new AuditLog(userId, username, action, entityType, entityId);
        auditLog.setId(id);
        auditLog.setTimestamp(timestamp);
        return auditLog;
    }
}