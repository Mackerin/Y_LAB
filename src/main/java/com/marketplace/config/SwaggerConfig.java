package com.marketplace.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import springfox.documentation.builders.ApiInfoBuilder;
import springfox.documentation.builders.PathSelectors;
import springfox.documentation.builders.RequestHandlerSelectors;
import springfox.documentation.service.ApiInfo;
import springfox.documentation.spi.DocumentationType;
import springfox.documentation.spring.web.plugins.Docket;
import springfox.documentation.swagger2.annotations.EnableSwagger2;

/**
 * Конфигурационный класс для настройки Swagger в приложении. Обеспечивает автоматическую генерацию документации REST API
 * на основе аннотаций контроллеров. Документация доступна через Swagger UI.
 */
@Configuration
@EnableSwagger2
public class SwaggerConfig {

    /**
     * Создаёт и настраивает корневой объект конфигурации Swagger. Указывает пакет для сканирования контроллеров,
     * отключает стандартные ответы и задаёт корневой путь для API.
     *
     * @return настроенный экземпляр {@link Docket}
     */
    @Bean
    public Docket api() {
        return new Docket(DocumentationType.SWAGGER_2)
                .apiInfo(apiInfo())
                .select()
                .apis(RequestHandlerSelectors.basePackage("com.marketplace.controller"))
                .paths(PathSelectors.any())
                .build()
                .useDefaultResponseMessages(false)
                .pathMapping("/");
    }

    /**
     * Формирует метаданные API - заголовок, описание, версию и лицензию. Информация отображается в шапке Swagger UI.
     *
     * @return объект {@link ApiInfo} с информацией о API
     */
    private ApiInfo apiInfo() {
        return new ApiInfoBuilder()
                .title("Product Catalog Service API")
                .description("REST API для управления каталогом товаров")
                .version("1.0.0")
                .license("MIT")
                .licenseUrl("https://opensource.org/licenses/MIT")
                .build();
    }

}