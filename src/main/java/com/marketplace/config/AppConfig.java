package com.marketplace.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.*;

/**
 * Основной конфигурационный класс корневого контекста Spring. Определяет общие бины приложения, а также настраивает
 * сканирование компонентов, поддержку AOP и импортирует модульные конфигурации.
 */
@Configuration
@ComponentScan("com.marketplace")
@EnableAspectJAutoProxy(proxyTargetClass = true)
@Import({
        DataSourceConfig.class,
        LiquibaseConfig.class,
        CacheConfig.class,
        WebConfig.class
})
public class AppConfig {

    /**
     * Создаёт и настраивает экземпляр {@link ObjectMapper} для сериализации и десериализации JSON. Регистрирует модуль
     * {@link JavaTimeModule} для корректной работы с типами Java 8+.
     *
     * @return настроенный экземпляр ObjectMapper
     */
    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        return mapper;
    }
}