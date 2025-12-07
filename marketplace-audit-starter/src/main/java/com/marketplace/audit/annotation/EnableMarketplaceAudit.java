package com.marketplace.audit.annotation;

import com.marketplace.audit.configuration.AuditAspectConfiguration;
import org.springframework.context.annotation.Import;

import java.lang.annotation.*;

/**
 * Активирует функциональность аудита в приложении Spring Boot. При её наличии Spring импортирует
 * {@link AuditAspectConfiguration}, что регистрирует аспект аудита и делает доступной аннотацию {@link Auditable} для
 * использования в бизнес-методах.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Import(AuditAspectConfiguration.class)
public @interface EnableMarketplaceAudit {
}