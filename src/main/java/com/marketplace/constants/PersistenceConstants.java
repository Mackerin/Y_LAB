package com.marketplace.constants;

/**
 * Константы, связанные с сохранением данных.
 */
public final class PersistenceConstants {

    public static final String DATA_DIR = "data";
    public static final String PRODUCTS_FILE = DATA_DIR + "/products.dat";
    public static final String USERS_FILE = DATA_DIR + "/users.dat";
    public static final String AUDIT_FILE = DATA_DIR + "/audit.dat";

    // Сообщения логирования
    public static final String PRODUCTS_SAVED = "✓ Сохранено товаров: ";
    public static final String USERS_SAVED = "✓ Сохранено пользователей: ";
    public static final String AUDIT_SAVED = "✓ Сохранено записей аудита: ";
    public static final String PRODUCTS_LOADED = "✓ Загружено товаров: ";
    public static final String USERS_LOADED = "✓ Загружено пользователей: ";
    public static final String AUDIT_LOADED = "✓ Загружено записей аудита: ";

    public static final String PRODUCTS_FILE_NOT_FOUND = "ℹ Файл товаров не найден, будет создан новый каталог";
    public static final String USERS_FILE_NOT_FOUND =
            "ℹ Файл пользователей не найден, будут созданы пользователи по умолчанию";
    public static final String AUDIT_FILE_NOT_FOUND = "ℹ Файл аудита не найден, будет создана новая история";

    public static final String IO_ERROR_SAVE_PRODUCTS = "✗ Ошибка сохранения товаров: ";
    public static final String IO_ERROR_SAVE_USERS = "✗ Ошибка сохранения пользователей: ";
    public static final String IO_ERROR_SAVE_AUDIT = "✗ Ошибка сохранения записей аудита: ";
    public static final String IO_ERROR_READ = "✗ Ошибка чтения файла: ";
    public static final String DIR_CREATE_ERROR = "Ошибка создания директории данных: ";
}