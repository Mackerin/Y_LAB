package com.marketplace.audit.configuration;

import com.marketplace.application.port.in.AuditUseCase;
import com.marketplace.application.port.in.UserUseCase;
import com.marketplace.audit.aspect.AuditAspect;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Конфигурационный класс, регистрирующий аспект аудита в контексте Spring. Активируется при наличии аннотации
 * {@link com.marketplace.audit.annotation.EnableMarketplaceAudit}. Зависит только от интерфейсов доменного уровня.
 */
@Configuration(proxyBeanMethods = false)
public class AuditAspectConfiguration {

    /**
     * Регистрирует бин аспекта аудита, внедряя необходимые доменные порты.
     *
     * @param auditUseCase порт для сохранения записей аудита
     * @param userUseCase  порт для получения данных о текущем пользователе
     * @return экземпляр аспекта аудита
     */
    @Bean
    public AuditAspect auditAspect(
            AuditUseCase auditUseCase,
            UserUseCase userUseCase) {
        return new AuditAspect(auditUseCase, userUseCase);
    }
}