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
    void loginWithValidUsernameLogTest() {
        auditService.logLogin("admin");
        verify(auditRepository, times(1)).save(any(AuditLog.class));
    }

    /**
     * Проверяет, что запись о выходе из системы сохраняется в репозиторий.
     */
    @Test
    void logoutWithValidUsernameLogTest() {
        auditService.logLogout("admin");
        verify(auditRepository, times(1)).save(any(AuditLog.class));
    }

    /**
     * Проверяет, что запись о бизнес-действии сохраняется в репозиторий.
     */
    @Test
    void productActionWithValidDataLogTest() {
        auditService.logProductAction("admin", "CREATE", "Товар создан");
        verify(auditRepository, times(1)).save(any(AuditLog.class));
    }

    /**
     * Проверяет, что попытка записи аудита с пустым или null именем пользователя вызывает исключение.
     */
    @Test
    void logActionWithEmptyOrNullUsernameTest() {
        assertThatThrownBy(() -> auditService.logLogin(""))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Имя пользователя не может быть null или пустым");

        assertThatThrownBy(() -> auditService.logLogin(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Имя пользователя не может быть null или пустым");
    }

    /**
     * Проверяет, что попытка записи аудита с пустым или null действием вызывает исключение.
     */
    @Test
    void logProductActionWithEmptyOrNullActionTest() {
        assertThatThrownBy(() -> auditService.logProductAction("admin", "", "Детали"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Действие не может быть null или пустым");

        assertThatThrownBy(() -> auditService.logProductAction("admin", null, "Детали"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Действие не может быть null или пустым");
    }

    /**
     * Проверяет, что попытка записи аудита с пустыми или null деталями товара вызывает исключение.
     */
    @Test
    void logProductActionWithEmptyOrNullDetailsTest() {
        assertThatThrownBy(() -> auditService.logProductAction("admin", "CREATE", ""))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Детали товара не могут быть null или пустыми");

        assertThatThrownBy(() -> auditService.logProductAction("admin", "CREATE", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Детали товара не могут быть null или пустыми");
    }

    /**
     * Проверяет, что получение всех записей аудита вызывает репозиторий.
     */
    @Test
    void getAllAuditLogsTest() {
        List<AuditLog> expected = List.of(new AuditLog("user", "ACTION", "Детали"));
        when(auditRepository.findAll()).thenReturn(expected);

        List<AuditLog> result = auditService.getAuditLogs();

        assertThat(result).isEqualTo(expected);
        verify(auditRepository, times(1)).findAll();
    }

    /**
     * Проверяет, что получение записей аудита по пользователю вызывает репозиторий.
     */
    @Test
    void getUserAuditLogsWithValidUsernameTest() {
        String username = "admin";
        List<AuditLog> expected = List.of(new AuditLog(username, "LOGIN", "Вход"));
        when(auditRepository.findByUsername(username)).thenReturn(expected);

        List<AuditLog> result = auditService.getUserAuditLogs(username);

        assertThat(result).isEqualTo(expected);
        verify(auditRepository, times(1)).findByUsername(username);
    }

    /**
     * Проверяет, что получение записей аудита с пустым или null именем пользователя вызывает исключение.
     */
    @Test
    void getUserAuditLogsWithEmptyOrNullUsernameTest() {
        assertThatThrownBy(() -> auditService.getUserAuditLogs(""))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Имя пользователя не может быть null или пустым");

        assertThatThrownBy(() -> auditService.getUserAuditLogs(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Имя пользователя не может быть null или пустым");
    }
}