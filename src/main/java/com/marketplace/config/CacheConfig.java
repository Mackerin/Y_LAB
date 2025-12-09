package com.marketplace.config;

import com.marketplace.domain.model.Product;
import com.marketplace.domain.service.CacheService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;

import java.util.List;

/**
 * Конфигурационный класс для настройки и создания кэшей приложения. Определяет отдельные кэши для хранения товаров
 * и результатов поиска с параметрами, загружаемыми из файла application.yml. Обеспечивает гибкую настройку времени
 * жизни и максимального размера для каждого типа кэша.
 */
@Configuration
@PropertySource(
        value = "classpath:application.yml",
        factory = YamlPropertySourceFactory.class
)
public class CacheConfig {

    @Value("${app.cache.product.ttl-ms}")
    private long productTtlMs;

    @Value("${app.cache.product.max-size}")
    private int productMaxSize;

    @Value("${app.cache.search.ttl-ms}")
    private long searchTtlMs;

    @Value("${app.cache.search.max-size}")
    private int searchMaxSize;

    /**
     * Создаёт и настраивает кэш для хранения отдельных товаров по их идентификатору.
     *
     * @return настроенный экземпляр {@link CacheService} для кэширования товаров
     */
    @Bean
    public CacheService<Long, Product> productCache() {
        return new CacheService<>(productTtlMs, productMaxSize);
    }

    /**
     * Создаёт и настраивает кэш для хранения результатов поиска товаров по строке запроса.
     *
     * @return настроенный экземпляр {@link CacheService} для кэширования результатов поиска
     */
    @Bean
    public CacheService<String, List<Product>> searchCache() {
        return new CacheService<>(searchTtlMs, searchMaxSize);
    }
}