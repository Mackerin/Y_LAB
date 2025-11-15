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

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Класс для запуска миграций базы данных с помощью Liquibase. Может работать как самостоятельно при старте приложения,
 * так и с уже готовым подключением к базе - в тестах с Testcontainers.
 */
public class LiquibaseMigrationRunner {

    /**
     * Запускает миграции Liquibase, используя настройки из {@link DatabaseConfig}. Перед применением миграций создаёт
     * схему service, так как Liquibase должен размещать свои служебные таблицы в уже существующей схеме.
     */
    public static void runMigrations() {
        DatabaseConfig config = new DatabaseConfig();
        try (Connection connection = config.getConnection()) {
            try (PreparedStatement stmt = connection.prepareStatement(
                    "CREATE SCHEMA IF NOT EXISTS service;")) {
                stmt.execute();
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
            System.out.println("✅ Liquibase миграции успешно применены.");
        } catch (SQLException | LiquibaseException e) {
            System.err.println("❌ Ошибка при применении Liquibase миграций:");
            e.printStackTrace();
            throw new RuntimeException("Не удалось применить миграции", e);
        }
    }

    /**
     * Применяет миграции Liquibase к заданному подключению.
     * Аналогично основному методу, гарантирует существование схемы для служебных таблиц. Используется в интеграционных
     * тестах с Testcontainers.
     *
     * @param connection      активное соединение с БД
     * @param liquibaseSchema имя схемы, в которой будут размещены служебные таблицы Liquibase
     * @param changelogPath   путь к master-файлу changelog в classpath
     * @throws RuntimeException ошибка при применении миграций
     */
    public static void runMigrations(Connection connection, String liquibaseSchema, String changelogPath) {
        try {
            try (var stmt = connection.createStatement()) {
                stmt.execute("CREATE SCHEMA IF NOT EXISTS service");
            }

            Database database = DatabaseFactory.getInstance()
                    .findCorrectDatabaseImplementation(new JdbcConnection(connection));
            database.setLiquibaseSchemaName(liquibaseSchema);

            Liquibase liquibase = new Liquibase(
                    changelogPath,
                    new ClassLoaderResourceAccessor(),
                    database
            );

            liquibase.update(new Contexts(), new LabelExpression());
        } catch (LiquibaseException | SQLException e) {
            throw new RuntimeException("Ошибка применения миграций к подключению", e);
        }
    }
}