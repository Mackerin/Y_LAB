package com.marketplace;

import com.marketplace.adapter.in.ConsoleMenu;
import com.marketplace.adapter.out.JdbcAuditRepository;
import com.marketplace.adapter.out.JdbcProductRepository;
import com.marketplace.adapter.out.JdbcUserRepository;
import com.marketplace.domain.service.AuditService;
import com.marketplace.domain.service.ProductService;
import com.marketplace.domain.service.UserService;
import com.marketplace.liquibase.LiquibaseMigrationRunner;
import com.marketplace.repository.rowmappers.AuditLogRowMapper;
import com.marketplace.repository.rowmappers.ProductRowMapper;
import com.marketplace.repository.rowmappers.UserRowMapper;

/**
 * Точка входа в приложение. Устанавливает схему для служебных таблиц Liquibase и применяет миграции базы данных через
 * {@link LiquibaseMigrationRunner}, создаёт репозитории, сервисы и UI-адаптер и запускает консольное меню.
 * Использует конфигурацию из application.properties для подключения к БД.
 */
public class Main {

    /**
     * Основной метод запуска приложения.
     *
     * @param args аргументы командной строки
     */
    public static void main(String[] args) {
        System.out.println("=== Запуск Сервиса каталога товаров ===");
        LiquibaseMigrationRunner.runMigrations();

        ProductRowMapper productRowMapper = ProductRowMapper.INSTANCE;
        UserRowMapper userRowMapper = UserRowMapper.INSTANCE;
        AuditLogRowMapper auditLogRowMapper = AuditLogRowMapper.INSTANCE;

        var productRepository = new JdbcProductRepository(productRowMapper);
        var userRepository = new JdbcUserRepository(userRowMapper);
        var auditRepository = new JdbcAuditRepository(auditLogRowMapper);

        var productService = new ProductService(productRepository);
        var userService = new UserService(userRepository);
        var auditService = new AuditService(auditRepository);

        var consoleMenu = new ConsoleMenu(productService, userService, auditService);
        System.out.println("=== Система готова к работе ===\n");
        consoleMenu.start();
    }
}