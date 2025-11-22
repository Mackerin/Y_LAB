package com.marketplace.mapper;

import com.marketplace.domain.model.AuditLog;
import com.marketplace.dto.AuditLogDto;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * Маппер для преобразования записей журнала аудита между доменной моделью и DTO. Обеспечивает безопасную и читаемую
 * передачу данных аудита через HTTP API.
 */
@Mapper
public interface AuditLogMapper {

    AuditLogMapper INSTANCE = Mappers.getMapper(AuditLogMapper.class);

    /**
     * Преобразует доменную запись аудита в DTO для передачи клиенту. Используется при запросе списка записей аудита
     * через эндпоинт GET /api/audit.
     *
     * @param auditLog запись аудита из доменной модели
     * @return DTO с данными аудита, пригодный для сериализации в JSON
     */
    AuditLogDto toDto(AuditLog auditLog);
}