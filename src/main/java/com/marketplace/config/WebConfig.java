package com.marketplace.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.PathMatchConfigurer;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

/**
 * Конфигурационный класс для настройки веб-слоя Spring MVC. Активирует поддержку REST-контроллеров, настраивает
 * сериализацию JSON, обработку статических ресурсов и правила сопоставления URL.
 */
@Configuration
@EnableWebMvc
@ComponentScan("com.marketplace.controller")
@Import(SwaggerConfig.class)
public class WebConfig implements WebMvcConfigurer {

    private final ObjectMapper objectMapper;

    /**
     * Конструктор с внедрением зависимости через Spring.
     *
     * @param objectMapper настроенный экземпляр {@link ObjectMapper}, определённый в корневом контексте
     */
    public WebConfig(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Настраивает конвертеры сообщений для обработки JSON в HTTP-запросах и ответах. Регистрирует
     * {@link MappingJackson2HttpMessageConverter} с кастомным {@link ObjectMapper}, поддерживающим JavaTime.
     *
     * @param converters список конвертеров, к которому добавляется JSON-конвертер
     */
    @Override
    public void configureMessageConverters(List<HttpMessageConverter<?>> converters) {
        MappingJackson2HttpMessageConverter converter = new MappingJackson2HttpMessageConverter();
        converter.setObjectMapper(objectMapper);
        converters.add(converter);
    }

    /**
     * Настраивает правила сопоставления URL-путей. Отключает автоматическое совпадение путей с завершающим слешем, что
     * обеспечивает строгую маршрутизацию и предотвращает неоднозначность.
     *
     * @param configurer объект для настройки правил сопоставления путей
     */
    @Override
    public void configurePathMatch(PathMatchConfigurer configurer) {
        configurer.setUseTrailingSlashMatch(false);
    }

    /**
     * Настраивает обработку статических ресурсов. Регистрирует обработчики для Swagger UI и WebJars, что позволяет
     * корректно отображать интерфейс Swagger UI в браузере.
     *
     * @param registry реестр обработчиков ресурсов
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/swagger-ui/**")
                .addResourceLocations("classpath:/META-INF/resources/webjars/springfox-swagger-ui/");

        registry.addResourceHandler("/webjars/**")
                .addResourceLocations("classpath:/META-INF/resources/webjars/");
    }
}