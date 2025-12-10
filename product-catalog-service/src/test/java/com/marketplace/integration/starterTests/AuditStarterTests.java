package com.marketplace.integration.starterTests;

import com.marketplace.application.port.in.AuditUseCase;
import com.marketplace.application.port.in.UserUseCase;
import com.marketplace.audit.annotation.Auditable;
import com.marketplace.audit.annotation.EnableMarketplaceAudit;
import com.marketplace.domain.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@SpringBootTest(classes = AuditStarterTests.TestConfig.class)
@EnableMarketplaceAudit
@DisplayName("Интеграционные тесты для marketplace-audit-starter")
class AuditStarterTests {

    private static final User USER = new User(2L, "user", "userPass", "USER", true);
    private static final User ADMIN = new User(1L, "admin", "adminPass", "ADMIN", true);

    @Autowired
    AuditUseCase auditUseCase;

    @Autowired
    UserUseCase userUseCase;

    @Autowired
    TestService testService;

    @BeforeEach
    void resetMocks() {
        reset(auditUseCase, userUseCase);
    }

    @Test
    @DisplayName("Вызов login() через UserUseCase вызывает аудит ВХОД")
    void loginTriggersAuditTest() {
        when(userUseCase.getCurrentUser()).thenReturn(USER);
        testService.login("user", "pass");

        verify(auditUseCase).saveAuditLog(argThat(log ->
                "ВХОД".equals(log.getAction()) &&
                        "user".equals(log.getUsername())
        ));
    }

    @Test
    @DisplayName("Метод добавления продукта вызывает аудит через AuditUseCase")
    void addProductTriggersAuditTest() {
        when(userUseCase.getCurrentUser()).thenReturn(ADMIN);
        testService.createProduct("Laptop");

        verify(auditUseCase).saveAuditLog(argThat(log ->
                "СОЗДАНИЕ_ПРОДУКТА".equals(log.getAction()) &&
                        "Product".equals(log.getEntityType()) &&
                        "admin".equals(log.getUsername())
        ));
    }

    @Test
    @DisplayName("Метод обновления продукта с @Auditable вызывает аудит ОБНОВЛЕНИЕ_ПРОДУКТА")
    void updateProductTriggersAuditTest() {
        when(userUseCase.getCurrentUser()).thenReturn(ADMIN);
        testService.updateProduct(100L, "Updated Laptop");

        verify(auditUseCase).saveAuditLog(argThat(log ->
                "ОБНОВЛЕНИЕ_ПРОДУКТА".equals(log.getAction()) &&
                        "Product".equals(log.getEntityType()) &&
                        "admin".equals(log.getUsername())
        ));
    }

    @Test
    @DisplayName("Метод удаления продукта с @Auditable вызывает аудит УДАЛЕНИЕ_ПРОДУКТА")
    void deleteProductTriggersAuditTest() {
        when(userUseCase.getCurrentUser()).thenReturn(ADMIN);
        testService.deleteProduct(100L);

        verify(auditUseCase).saveAuditLog(argThat(log ->
                "УДАЛЕНИЕ_ПРОДУКТА".equals(log.getAction()) &&
                        "Product".equals(log.getEntityType()) &&
                        "admin".equals(log.getUsername())
        ));
    }

    @Test
    @DisplayName("Вызов logout() через UserUseCase вызывает аудит ВЫХОД")
    void logoutTriggersAuditTest() {
        when(userUseCase.getCurrentUser()).thenReturn(USER);
        testService.logout();

        verify(auditUseCase).saveAuditLog(argThat(log ->
                "ВЫХОД".equals(log.getAction()) &&
                        "user".equals(log.getUsername())
        ));
    }

    @Test
    @DisplayName("Метод без @Auditable не вызывает аудит")
    void nonAuditedMethodDoesNotTriggerAuditTest() {
        when(userUseCase.getCurrentUser()).thenReturn(USER);
        testService.filterProduct();

        verify(auditUseCase, never()).saveAuditLog(any());
    }

    static class TestService {
        @Auditable(action = "ВХОД", entityType = "User")
        public boolean login(String username, String password) {
            return true;
        }

        @Auditable(action = "СОЗДАНИЕ_ПРОДУКТА", entityType = "Product")
        public void createProduct(String name) {
        }

        @Auditable(action = "ОБНОВЛЕНИЕ_ПРОДУКТА", entityType = "Product")
        public void updateProduct(Long id, String name) {
        }

        @Auditable(action = "УДАЛЕНИЕ_ПРОДУКТА", entityType = "Product")
        public void deleteProduct(Long id) {
        }

        @Auditable(action = "ВЫХОД", entityType = "User")
        public void logout() {
        }

        public void filterProduct() {
        }
    }

    @Configuration
    @EnableMarketplaceAudit
    @EnableAspectJAutoProxy
    static class TestConfig {
        @Bean
        public TestService testService() {
            return new TestService();
        }

        @Bean
        public AuditUseCase auditUseCase() {
            return mock(AuditUseCase.class);
        }

        @Bean
        public UserUseCase userUseCase() {
            return mock(UserUseCase.class);
        }
    }
}