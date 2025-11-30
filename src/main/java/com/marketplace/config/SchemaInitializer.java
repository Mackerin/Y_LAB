package com.marketplace.config;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Инициализатор схем базы данных. Обеспечивает создание служебной схемы 'service' при запуске приложения.
 */
@Component
public class SchemaInitializer implements InitializingBean {

    private final JdbcTemplate jdbcTemplate;

    /**
     * Конструктор с внедрением зависимости через Spring.
     *
     * @param jdbcTemplate шаблон для выполнения SQL-запросов к базе данных
     */
    @Autowired
    public SchemaInitializer(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Выполняется после инициализации всех свойств бина. Создаёт схему 'service', если она ещё не существует.
     */
    @Override
    public void afterPropertiesSet() {
        try {
            jdbcTemplate.execute("CREATE SCHEMA IF NOT EXISTS service");
            System.out.println("✅ Схема 'service' успешно создана");
        } catch (Exception e) {
            System.err.println("❌ Ошибка при создании схемы 'service': " + e.getMessage());
        }
    }
}