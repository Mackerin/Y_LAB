package com.marketplace.config;

import liquibase.integration.spring.SpringLiquibase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;

import javax.sql.DataSource;

/**
 * Конфигурационный класс для интеграции Liquibase с контекстом Spring. Отвечает за настройку миграций базы данных -
 * указывает путь к changelog-файлу, схемы по умолчанию и схему для служебных таблиц Liquibase. Использует параметры из
 * файла application.yml.
 */
@Configuration
@PropertySource(
        value = "classpath:application.yml",
        factory = YamlPropertySourceFactory.class
)
public class LiquibaseConfig {

    @Value("${spring.liquibase.change-log}")
    private String changeLog;

    @Value("${spring.liquibase.default-schema}")
    private String defaultSchema;

    @Value("${spring.liquibase.liquibase-schema}")
    private String liquibaseSchema;

    /**
     * Создаёт и настраивает бин {@link SpringLiquibase} для автоматического выполнения миграций при запуске приложения.
     *
     * @param dataSource источник данных, к которому будут применяться миграции
     * @return настроенный экземпляр {@link SpringLiquibase}
     */
    @Bean
    public SpringLiquibase liquibase(DataSource dataSource) {
        SpringLiquibase liquibase = new SpringLiquibase();
        liquibase.setDataSource(dataSource);
        liquibase.setChangeLog(changeLog);
        liquibase.setDefaultSchema(defaultSchema);
        liquibase.setLiquibaseSchema(liquibaseSchema);
        return liquibase;
    }
}