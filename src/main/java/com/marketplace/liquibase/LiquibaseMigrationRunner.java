package com.marketplace.liquibase;

import com.marketplace.config.DatabaseConfig;
import liquibase.Contexts;
import liquibase.LabelExpression;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.exception.LiquibaseException;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Класс для запуска миграций базы данных с помощью Liquibase. Может работать как самостоятельно при старте приложения,
 * так и с уже готовым подключением к базе - в тестах с Testcontainers.
 */
public class LiquibaseMigrationRunner {

    private static final Logger log = LoggerFactory.getLogger(LiquibaseMigrationRunner.class);

    /**
     * Запускает миграции Liquibase с настройками из DatabaseConfig.
     */
    public static void runMigrations() {
        DatabaseConfig config = new DatabaseConfig();
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            log.error("❌ PostgreSQL драйвер не найден!", e);
            throw new RuntimeException("PostgreSQL драйвер не найден", e);
        }

        try (Connection connection = config.getConnection()) {

            try (Statement stmt = connection.createStatement()) {
                stmt.execute("CREATE SCHEMA IF NOT EXISTS service;");
                log.info("✅ Схема 'service' проверена/создана");
            }

            Database database = DatabaseFactory.getInstance()
                    .findCorrectDatabaseImplementation(new JdbcConnection(connection));

            database.setLiquibaseSchemaName(config.getLiquibaseSchema());

            Liquibase liquibase = new Liquibase(
                    config.getChangelogPath(),
                    new ClassLoaderResourceAccessor(),
                    database
            );

            liquibase.update(new Contexts(), new LabelExpression());
            log.info("✅ Liquibase миграции успешно применены.");

        } catch (SQLException | LiquibaseException e) {
            log.error("❌ Ошибка при применении миграций Liquibase", e);
            throw new RuntimeException("Не удалось применить миграции", e);
        }
    }

    /**
     * Запуск миграций для конкретного подключения (для тестов с Testcontainers).
     */
    public static void runMigrations(Connection connection, String liquibaseSchema, String changelogPath) {
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("CREATE SCHEMA IF NOT EXISTS " + liquibaseSchema + ";");
            log.info("✅ Схема '{}' проверена/создана", liquibaseSchema);
        } catch (SQLException e) {
            log.error("❌ Ошибка при создании схемы '{}'", liquibaseSchema, e);
            throw new RuntimeException("Не удалось создать схему " + liquibaseSchema, e);
        }

        try {
            Database database = DatabaseFactory.getInstance()
                    .findCorrectDatabaseImplementation(new JdbcConnection(connection));
            database.setLiquibaseSchemaName(liquibaseSchema);

            Liquibase liquibase = new Liquibase(
                    changelogPath,
                    new ClassLoaderResourceAccessor(),
                    database
            );

            liquibase.update(new Contexts(), new LabelExpression());
            log.info("✅ Liquibase миграции применены к подключению.");
        } catch (LiquibaseException e) {
            log.error("❌ Ошибка применения миграций к подключению", e);
            throw new RuntimeException("Ошибка применения миграций к подключению", e);
        }
    }
}
