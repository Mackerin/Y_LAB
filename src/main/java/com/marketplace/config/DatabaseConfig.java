package com.marketplace.config;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Класс конфигурации подключения к базе данных. Загружает параметры подключения из системных свойств или из файла
 * application.properties.
 */
public class DatabaseConfig {

    private final String url;
    private final String username;
    private final String password;
    private final String driver;
    private final String liquibaseSchema;
    private final String changelogPath;

    /**
     * Инициализирует конфигурацию базы данных.
     *
     * @throws RuntimeException если файл application.properties не найден или произошла ошибка при его чтении
     */
    public DatabaseConfig() {
        String sysUrl = System.getProperty("db.url");
        String sysUser = System.getProperty("db.username");
        String sysPass = System.getProperty("db.password");

        if (sysUrl != null && sysUser != null && sysPass != null) {
            this.url = sysUrl;
            this.username = sysUser;
            this.password = sysPass;
            this.driver = System.getProperty("db.driver", "org.postgresql.Driver");
            this.liquibaseSchema = System.getProperty("liquibase.liquibaseSchema", "service");
            this.changelogPath = System.getProperty("liquibase.changelog",
                    "db/changelog/db.changelog-master.xml");
        } else {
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
            this.driver = props.getProperty("db.driver", "org.postgresql.Driver");
            this.liquibaseSchema = props.getProperty("liquibase.liquibaseSchema", "service");
            this.changelogPath = props.getProperty("liquibase.changelog",
                    "db/changelog/db.changelog-master.xml");
        }
    }

    /**
     * Создает и возвращает подключение к базе данных используя настроенные параметры.
     *
     * @return объект Connection для работы с базой данных
     * @throws SQLException если произошла ошибка при установке соединения
     */
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, username, password);
    }

    /**
     * Возвращает путь к файлу changelog для Liquibase.
     *
     * @return строку с путем к файлу changelog
     */
    public String getChangelogPath() {
        return changelogPath;
    }

    /**
     * Возвращает название схемы для таблиц Liquibase.
     *
     * @return строку с названием схемы Liquibase
     */
    public String getLiquibaseSchema() {
        return liquibaseSchema;
    }
}