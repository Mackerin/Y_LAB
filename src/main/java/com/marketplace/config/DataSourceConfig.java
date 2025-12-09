package com.marketplace.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

/**
 * Конфигурационный класс для настройки подключения к базе данных. Использует HikariCP в качестве пула соединений и
 * загружает параметры из файла application.yml. Обеспечивает создание бинов {@link DataSource} и {@link JdbcTemplate}
 * для работы с БД.
 */
@Configuration
@PropertySource(
        value = "classpath:application.yml",
        factory = YamlPropertySourceFactory.class
)
public class DataSourceConfig {

    @Value("${spring.datasource.url}")
    private String url;

    @Value("${spring.datasource.username}")
    private String username;

    @Value("${spring.datasource.password}")
    private String password;

    @Value("${spring.datasource.driver-class-name}")
    private String driverClassName;

    @Value("${spring.datasource.hikari.maximum-pool-size:10}")
    private int maxPoolSize;

    @Value("${spring.datasource.hikari.minimum-idle:2}")
    private int minIdle;

    /**
     * Создаёт и настраивает пул соединений HikariCP на основе параметров из конфигурации.
     *
     * @return настроенный экземпляр {@link DataSource}
     */
    @Bean
    public DataSource dataSource() {
        HikariDataSource dataSource = new HikariDataSource();
        dataSource.setJdbcUrl(url);
        dataSource.setUsername(username);
        dataSource.setPassword(password);
        dataSource.setDriverClassName(driverClassName);
        dataSource.setMaximumPoolSize(maxPoolSize);
        dataSource.setMinimumIdle(minIdle);
        return dataSource;
    }

    /**
     * Создаёт бин {@link JdbcTemplate} для упрощённого выполнения SQL-запросов. Использует настроенный {@link DataSource}
     * для получения соединений.
     *
     * @param dataSource источник данных, настроенный в этом конфигурационном классе
     * @return экземпляр {@link JdbcTemplate}, готовый к использованию в репозиториях
     */
    @Bean
    public JdbcTemplate jdbcTemplate(DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }
}