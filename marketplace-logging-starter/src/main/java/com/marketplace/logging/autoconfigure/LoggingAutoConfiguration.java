package com.marketplace.logging.autoconfigure;

import com.marketplace.logging.aspect.LoggingAspect;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Автоматическая конфигурация для стартера логирования времени выполнения методов. Регистрирует аспект
 * {@link LoggingAspect}, если в classpath присутствует AspectJ. Активируется автоматически при подключении модуля
 * marketplace-logging-starter.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnClass(LoggingAspect.class)
public class LoggingAutoConfiguration {

    /**
     * Создаёт бин аспекта логирования времени выполнения.
     *
     * @return экземпляр {@link LoggingAspect}
     */
    @Bean
    public LoggingAspect loggingAspect() {
        return new LoggingAspect();
    }
}