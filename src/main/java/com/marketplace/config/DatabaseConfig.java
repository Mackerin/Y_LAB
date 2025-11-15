package com.marketplace.config;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Класс конфигурации подключения к базе данных.
 * Загружает параметры подключения и настройки Liquibase из файла application.properties.
 */
public class DatabaseConfig {

    private final String url;
    private final String username;
    private final String password;
    private final String driver;
    private final String liquibaseSchema;

    /**
     * Инициализирует конфигурацию, загружая параметры из файла.
     * - db.url - URL подключения к PostgreSQL
     * - db.username - имя пользователя БД
     * - db.password - пароль пользователя
     * - liquibase.liquibaseSchema - схема для служебных таблиц Liquibase (используется service)
     *
     * @throws RuntimeException если файл конфигурации не найден или возникла ошибка при его чтении
     */
    public DatabaseConfig() {
        Properties props = new Properties();
        try (InputStream input = getClass().getClassLoader()
                .getResourceAsStream("application.properties")) {
            if (input == null) {
                throw new RuntimeException("Файл application.properties не найден в classpath");
            }
            props.load(input);
        } catch (IOException e) {
            throw new RuntimeException("Ошибка при загрузке application.properties", e);
        }

        this.url = props.getProperty("db.url");
        this.username = props.getProperty("db.username");
        this.password = props.getProperty("db.password");
        this.driver = props.getProperty("db.driver");
        this.liquibaseSchema = props.getProperty("liquibase.liquibaseSchema");
    }

    /**
     * Создаёт новое подключение к базе данных, используя параметры из конфигурационного файла.
     *
     * @return активное соединение с базой данных
     * @throws SQLException ошибка при установке соединения
     */
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, username, password);
    }

    /**
     * Возвращает путь к master-файлу миграций Liquibase. Значение берётся из свойства liquibase.changelog в
     * application.properties.
     *
     * @return путь к changelog-файлу в classpath
     */
    public String getChangelogPath() {
        return new Properties() {{
            try (InputStream in = getClass().getClassLoader()
                    .getResourceAsStream("application.properties")) {
                if (in != null) load(in);
            } catch (IOException ignored) {
            }
        }}.getProperty("liquibase.changelog");
    }

    /**
     * Возвращает имя схемы, в которой Liquibase должен хранить свои служебные таблицы.
     *
     * @return имя схемы для служебных таблиц (service)
     */
    public String getLiquibaseSchema() {
        return liquibaseSchema;
    }
}