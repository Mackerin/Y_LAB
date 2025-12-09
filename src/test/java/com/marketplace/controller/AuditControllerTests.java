package com.marketplace.controller;

import com.marketplace.domain.model.AuditLog;
import com.marketplace.domain.service.AuditService;
import com.marketplace.domain.service.UserService;
import com.marketplace.dto.AuditLogDto;
import com.marketplace.mapper.AuditLogMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
@DisplayName("Тесты для AuditController")
class AuditControllerTests {

    @Mock
    private AuditService auditService;

    @Mock
    private AuditLogMapper auditLogMapper;

    @Mock
    private UserService userService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        AuditController controller = new AuditController(auditService, auditLogMapper, userService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    @DisplayName("Получение всех записей аудита возвращает 403 Forbidden, если пользователь не админ")
    void getAllAuditLogsWhenUserIsNotAdminTest() throws Exception {
        when(userService.isAdmin()).thenReturn(false);

        mockMvc.perform(get("/api/audit")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Получение всех записей аудита возвращает пустой массив, если журнал пуст")
    void getAllAuditLogsWhenNoLogsTest() throws Exception {
        when(userService.isAdmin()).thenReturn(true);
        when(auditService.getAuditLogs()).thenReturn(List.of());

        mockMvc.perform(get("/api/audit")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @DisplayName("Получение всех записей аудита возвращает список записей, если пользователь админ")
    void getAllAuditLogsWhenUserIsAdminTest() throws Exception {
        when(userService.isAdmin()).thenReturn(true);

        LocalDateTime now = LocalDateTime.now();
        AuditLog log1 = new AuditLog(2L, "user1", "ACTION", "Product", 10L);
        AuditLog log2 = new AuditLog(3L, "user2", "ACTION2", "Order", 20L);
        log1.setId(1L);
        log1.setTimestamp(now);
        log2.setId(2L);
        log2.setTimestamp(now);

        when(auditService.getAuditLogs()).thenReturn(List.of(log1, log2));
        when(auditLogMapper.toDto(log1))
                .thenReturn(new AuditLogDto(1L, 2L, "user1", "ACTION", "Product",
                        10L, now));
        when(auditLogMapper.toDto(log2))
                .thenReturn(new AuditLogDto(2L, 3L, "user2", "ACTION2", "Order",
                        20L, now));

        mockMvc.perform(get("/api/audit")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].username").value("user1"))
                .andExpect(jsonPath("$[1].username").value("user2"));
    }

    @Test
    @DisplayName("Получение записей аудита по пользователю возвращает 403 Forbidden, если пользователь не админ")
    void getAuditLogsByUserIdWhenUserIsNotAdminTest() throws Exception {
        when(userService.isAdmin()).thenReturn(false);

        mockMvc.perform(get("/api/audit/user/5")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Получение записей аудита по пользователю возвращает 400 при ID = 0")
    void getAuditLogsByUserIdWhenIdIsZeroTest() throws Exception {
        when(userService.isAdmin()).thenReturn(true);
        when(auditService.getUserAuditLogs(0L))
                .thenThrow(new IllegalArgumentException("Некорректный ID"));

        mockMvc.perform(get("/api/audit/user/0")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Получение записей аудита по пользователю возвращает 400 при отрицательном ID")
    void getAuditLogsByUserIdWhenIdIsNegativeTest() throws Exception {
        when(userService.isAdmin()).thenReturn(true);
        when(auditService.getUserAuditLogs(-5L))
                .thenThrow(new IllegalArgumentException("Некорректный ID"));

        mockMvc.perform(get("/api/audit/user/-5")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Получение записей аудита по пользователю возвращает список записей при валидном ID и правах админа")
    void getAuditLogsByUserWhenUserIsAdminTest() throws Exception {
        when(userService.isAdmin()).thenReturn(true);

        LocalDateTime now = LocalDateTime.now();
        AuditLog log = new AuditLog(5L, "user5", "LOGIN", "User", null);
        log.setId(3L);
        log.setTimestamp(now);

        when(auditService.getUserAuditLogs(5L)).thenReturn(List.of(log));
        when(auditLogMapper.toDto(log))
                .thenReturn(new AuditLogDto(3L, 5L, "user5", "LOGIN", "User",
                        null, now));

        mockMvc.perform(get("/api/audit/user/5")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].action").value("LOGIN"));
    }

    @Test
    @DisplayName("Получение записей аудита по пользователю возвращает 500 при неожиданном исключении")
    void getAuditLogsWhenUnexpectedExceptionTest() throws Exception {
        when(userService.isAdmin()).thenReturn(true);
        when(auditService.getUserAuditLogs(5L))
                .thenThrow(new RuntimeException("DB down"));

        mockMvc.perform(get("/api/audit/user/5")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isInternalServerError());
    }
}