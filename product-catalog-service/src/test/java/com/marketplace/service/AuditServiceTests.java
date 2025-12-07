package com.marketplace.service;

import com.marketplace.application.port.out.AuditRepository;
import com.marketplace.domain.model.AuditLog;
import com.marketplace.service.AuditService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Тесты для AuditService")
class AuditServiceTests {

    @Mock
    private AuditRepository auditRepository;

    private AuditService auditService;

    @BeforeEach
    void setUp() {
        auditService = new AuditService(auditRepository);
    }

    @Test
    @DisplayName("Получение всех записей аудита возвращает данные из репозитория")
    void getAllAuditLogsTest() {
        List<AuditLog> expected = List.of(
                new AuditLog(1L, "testuser", "ACTION", "User", 1L)
        );
        when(auditRepository.findAll()).thenReturn(expected);

        List<AuditLog> result = auditService.getAuditLogs();

        assertThat(result).isEqualTo(expected);
        verify(auditRepository).findAll();
    }

    @Test
    @DisplayName("Получение записей аудита по пользователю возвращает данные из репозитория")
    void getUserAuditLogsWithValidUserIdTest() {
        Long userId = 1L;
        List<AuditLog> expected = List.of(
                new AuditLog(userId, "admin", "LOGIN", "User", userId)
        );
        when(auditRepository.findByUserId(userId)).thenReturn(expected);

        List<AuditLog> result = auditService.getUserAuditLogs(userId);

        assertThat(result).isEqualTo(expected);
        verify(auditRepository).findByUserId(userId);
    }

    @Test
    @DisplayName("Попытка получить записи аудита с null ID пользователя вызывает исключение")
    void getUserAuditLogsWithNullUserIdTest() {
        assertThatThrownBy(() -> auditService.getUserAuditLogs(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Идентификатор пользователя не может быть null");
    }
}