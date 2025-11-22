package com.marketplace.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Аннотация для пометки методов, действия в которых должны быть зафиксированы в журнале аудита. Применяется к публичным
 * методам сервисов. Аспект {@link com.marketplace.aspect.LoggingAspect} перехватывает такие методы и автоматически
 * записывает событие через {@link com.marketplace.application.port.in.AuditUseCase}.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Auditable {

    /**
     * Тип действия, которое будет записано в журнал аудита.
     *
     * @return строковое представление действия
     */
    String action();

    /**
     * Тип сущности, над которой выполняется действие. По умолчанию - "Product".
     *
     * @return тип сущности
     */
    String entityType() default "Product";
}