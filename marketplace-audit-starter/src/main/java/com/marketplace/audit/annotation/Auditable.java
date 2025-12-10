package com.marketplace.audit.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Аннотация для пометки методов, действия в которых должны быть зафиксированы в журнале аудита. Применяется к публичным
 * методам сервисов. Аспекты перехватывают такие методы и автоматически записывают событие через
 * {@link com.marketplace.application.port.in.AuditUseCase}.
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