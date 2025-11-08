package com.marketplace.constants;

/**
 * Константы сообщений валидации для всех доменных сущностей.
 */
public final class ValidationMessagesConstants {

    // Общие
    public static final String CANNOT_BE_NULL = " не может быть null";
    public static final String CANNOT_BE_EMPTY = " не может быть пустым или null";

    // Product
    public static final String PRODUCT_NULL = "Товар" + CANNOT_BE_NULL;
    public static final String PRODUCT_NAME_EMPTY = "Название товара" + CANNOT_BE_EMPTY;
    public static final String PRICE_NEGATIVE = "Цена не может быть null или отрицательной";
    public static final String STOCK_NEGATIVE = "Остаток должен быть неотрицательным";
    public static final String CATEGORY_NULL = "Категория" + CANNOT_BE_NULL;
    public static final String ID_MUST_BE_POSITIVE = "ID товара должен быть положительным";
    public static final String SEARCH_KEYWORD_EMPTY = "Ключевое слово для поиска" + CANNOT_BE_EMPTY;
    public static final String BRAND_EMPTY = "Бренд" + CANNOT_BE_EMPTY;
    public static final String PRICE_RANGE_NULL = "Диапазон цен не может быть null";
    public static final String PRICES_MUST_BE_NON_NEGATIVE = "Цены должны быть неотрицательными";
    public static final String MIN_PRICE_EXCEEDS_MAX = "Минимальная цена не может превышать максимальную";

    // User
    public static final String USERNAME_EMPTY = "Имя пользователя" + CANNOT_BE_EMPTY;
    public static final String PASSWORD_EMPTY = "Пароль" + CANNOT_BE_EMPTY;

    // Audit
    public static final String AUDIT_USERNAME_EMPTY = "Имя пользователя не может быть null или пустым";
    public static final String ACTION_EMPTY = "Действие не может быть null или пустым";
    public static final String PRODUCT_DETAILS_EMPTY = "Детали товара не могут быть null или пустыми";

    // Общие сообщения
    public static final String PRODUCT_NOT_FOUND_WITH_ID = "Товар не найден с ID: ";
}