package com.marketplace.domain.service;

import com.marketplace.application.port.out.AuditRepository;
import com.marketplace.domain.model.AuditLog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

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
    @DisplayName("Вход с корректным ID пользователя и именем успешно сохраняется в аудит")
    void loginWithValidUserIdAndUsernameLogTest() {
        auditService.logLogin(1L, "admin");
        verify(auditRepository).save(any(AuditLog.class));
    }

    @Test
    @DisplayName("Выход с корректным ID пользователя и именем успешно сохраняется в аудит")
    void logoutWithValidUserIdAndUsernameLogTest() {
        auditService.logLogout(1L, "admin");
        verify(auditRepository).save(any(AuditLog.class));
    }

    @Test
    @DisplayName("Действие с товаром с корректными данными успешно сохраняется в аудит")
    void productActionWithValidDataLogTest() {
        auditService.logProductAction(1L, "admin", "CREATE", "Товар создан",
                100L);
        verify(auditRepository).save(any(AuditLog.class));
    }

    @Test
    @DisplayName("Попытка записать аудит с null ID пользователя вызывает исключение")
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

    @Test
    @DisplayName("Попытка записать аудит с пустым или null именем пользователя вызывает исключение")
    void logActionWithEmptyOrNullUsernameTest() {
        assertThatThrownBy(() -> auditService.logLogin(1L, ""))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Имя пользователя не может быть null или пустым");

        assertThatThrownBy(() -> auditService.logLogin(1L, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Имя пользователя не может быть null или пустым");
    }

    @Test
    @DisplayName("Попытка записи аудита с пустым или null действием вызывает исключение")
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