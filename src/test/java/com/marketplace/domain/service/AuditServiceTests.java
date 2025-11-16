package com.marketplace.domain.service;

import com.marketplace.application.port.out.AuditRepository;
import com.marketplace.domain.model.AuditLog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Набор unit-тестов для AuditService.
 * Проверяет логику ведения журнала аудита и валидацию входных данных.
 */
@ExtendWith(MockitoExtension.class)
class AuditServiceTests {

    @Mock
    private AuditRepository auditRepository;

    private AuditService auditService;

    /**
     * Инициализирует тестовые зависимости перед каждым тестом.
     */
    @BeforeEach
    void setUp() {
        auditService = new AuditService(auditRepository);
    }

    /**
     * Проверяет, что запись о входе в систему сохраняется в репозиторий.
     */
    @Test
    void loginWithValidUserIdAndUsernameLogTest() {
        auditService.logLogin(1L, "admin");
        verify(auditRepository, times(1)).save(any(AuditLog.class));
    }

    /**
     * Проверяет, что запись о выходе из системы сохраняется в репозиторий.
     */
    @Test
    void logoutWithValidUserIdAndUsernameLogTest() {
        auditService.logLogout(1L, "admin");
        verify(auditRepository, times(1)).save(any(AuditLog.class));
    }

    /**
     * Проверяет, что запись о бизнес-действии сохраняется в репозиторий.
     */
    @Test
    void productActionWithValidDataLogTest() {
        auditService.logProductAction(1L, "admin", "CREATE", "Товар создан",
                100L);
        verify(auditRepository, times(1)).save(any(AuditLog.class));
    }

    /**
     * Проверяет, что попытка записи аудита с null userId вызывает исключение.
     */
    @Test
    void logActionWithNullUserIdTest() {
        assertThatThrownBy(() -> auditService.logLogin(null, "admin"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Идентификатор пользователя не может быть null");

        assertThatThrownBy(() -> auditService.logLogout(null, "admin"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Идентификатор пользователя не может быть null");

        assertThatThrownBy(() -> auditService.logProductAction(null, "admin", "CREATE",
                "Детали", 1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Идентификатор пользователя не может быть null");
    }

    /**
     * Проверяет, что попытка записи аудита с пустым или null именем пользователя вызывает исключение.
     */
    @Test
    void logActionWithEmptyOrNullUsernameTest() {
        assertThatThrownBy(() -> auditService.logLogin(1L, ""))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Имя пользователя не может быть null или пустым");

        assertThatThrownBy(() -> auditService.logLogin(1L, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Имя пользователя не может быть null или пустым");
    }

    /**
     * Проверяет, что попытка записи аудита с пустым или null действием вызывает исключение.
     */
    @Test
    void logProductActionWithEmptyOrNullActionTest() {
        assertThatThrownBy(() -> auditService.logProductAction(1L, "admin", "",
                "Детали", 1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Действие не может быть null или пустым");

        assertThatThrownBy(() -> auditService.logProductAction(1L, "admin", null,
                "Детали", 1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Действие не может быть null или пустым");
    }

    /**
     * Проверяет, что получение всех записей аудита вызывает репозиторий.
     */
    @Test
    void getAllAuditLogsTest() {
        List<AuditLog> expected = List.of(
                new AuditLog(1L, "testuser", "ACTION", "User", 1L)
        );
        when(auditRepository.findAll()).thenReturn(expected);

        List<AuditLog> result = auditService.getAuditLogs();

        assertThat(result).isEqualTo(expected);
        verify(auditRepository, times(1)).findAll();
    }

    /**
     * Проверяет, что получение записей аудита по пользователю вызывает репозиторий.
     */
    @Test
    void getUserAuditLogsWithValidUserIdTest() {
        Long userId = 1L;
        List<AuditLog> expected = List.of(
                new AuditLog(userId, "admin", "LOGIN", "User", userId)
        );
        when(auditRepository.findByUserId(userId)).thenReturn(expected);

        List<AuditLog> result = auditService.getUserAuditLogs(userId);

        assertThat(result).isEqualTo(expected);
        verify(auditRepository, times(1)).findByUserId(userId);
    }

    /**
     * Проверяет, что получение записей аудита с null userId вызывает исключение.
     */
    @Test
    void getUserAuditLogsWithNullUserIdTest() {
        assertThatThrownBy(() -> auditService.getUserAuditLogs(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Идентификатор пользователя не может быть null");
    }
}