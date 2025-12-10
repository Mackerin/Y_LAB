package com.marketplace;

import com.marketplace.audit.annotation.EnableMarketplaceAudit;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Основной класс запуска сервиса каталога товаров. Этот класс инициализирует Spring Boot-приложение, включает
 * автоматическую конфигурацию компонентов, сканирование компонентов и настройку встроенного веб-сервера. Также
 * активируется модуль аудита через аннотацию {@link EnableMarketplaceAudit}.
 */
@SpringBootApplication
@EnableMarketplaceAudit
public class ProductCatalogServiceApplication {

    /**
     * Точка входа для запуска сервиса каталога товаров. Метод инициализирует и запускает Spring Boot-контекст, загружая
     * все необходимые бины, настраивая инфраструктурные компоненты и активируя функциональность, определённую в
     * аннотациях уровня приложения. После успешного запуска сервис становится доступен по настроенным endpoint'ам.
     *
     * @param args аргументы командной строки
     */
    public static void main(String[] args) {
        SpringApplication.run(ProductCatalogServiceApplication.class, args);
    }
}