package com.marketplace.liquibase;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Слушатель жизненного цикла веб-приложения, обеспечивающий автоматическое применение миграций базы данных Liquibase
 * при запуске контейнера сервлетов. Этот класс реализует интерфейс {@link ServletContextListener} и регистрируется
 * как слушатель через аннотацию {@link WebListener}.
 */
@WebListener
public class LiquibaseStartupListener implements ServletContextListener {

    private static final Logger log = LoggerFactory.getLogger(LiquibaseStartupListener.class);

    /**
     * Метод вызывается контейнером сервлетов при инициализации веб-приложения. Создаёт схему service. Применяет все
     * миграции из master-файла changelog. Логирует успешное завершение или ошибку инициализации БД.
     *
     * @param sce объект события, содержащие контекст веб-приложения
     */
    @Override
    public void contextInitialized(ServletContextEvent sce) {
        log.info("Инициализация базы данных с помощью Liquibase...");
        try {
            LiquibaseMigrationRunner.runMigrations();
            log.info("✅ Миграции Liquibase успешно применены. Приложение готово к работе.");
        } catch (RuntimeException e) {
            log.error("❌ Критическая ошибка при применении миграций Liquibase", e);
            throw e;
        }
    }

    /**
     * Метод вызывается при остановке веб-приложения.
     *
     * @param sce объект события контекста
     */
    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        log.info("Веб-приложение остановлено. Ресурсы Liquibase не требуют очистки.");
    }
}