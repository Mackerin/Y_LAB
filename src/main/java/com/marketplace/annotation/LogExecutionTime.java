package com.marketplace.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Аннотация для автоматического замера времени выполнения метода. При применении к
 * {@link com.marketplace.aspect.LoggingAspect} записывает в лог имя метода и продолжительность его выполнения в
 * миллисекундах.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface LogExecutionTime {
}