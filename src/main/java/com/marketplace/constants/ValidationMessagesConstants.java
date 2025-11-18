package com.marketplace.constants;

import lombok.experimental.UtilityClass;

/**
 * Константы сообщений валидации для всех доменных сущностей.
 */
@UtilityClass
public class ValidationMessagesConstants {

    /**
     * Общие константы.
     */
    public String CANNOT_BE_NULL = " не может быть null";
    public String CANNOT_BE_EMPTY = " не может быть пустым или null";

    /**
     * Константы для продуктов.
     */
    public String PRODUCT_NULL = "Товар" + CANNOT_BE_NULL;
    public String PRODUCT_NAME_EMPTY = "Название товара" + CANNOT_BE_EMPTY;
    public String PRICE_NEGATIVE = "Цена не может быть null или отрицательной";
    public String STOCK_NEGATIVE = "Остаток должен быть неотрицательным";
    public String CATEGORY_NULL = "Категория" + CANNOT_BE_NULL;
    public String ID_MUST_BE_POSITIVE = "ID товара должен быть положительным";
    public String SEARCH_KEYWORD_EMPTY = "Ключевое слово для поиска" + CANNOT_BE_EMPTY;
    public String BRAND_EMPTY = "Бренд" + CANNOT_BE_EMPTY;
    public String PRICE_RANGE_NULL = "Диапазон цен не может быть null";
    public String PRICES_MUST_BE_NON_NEGATIVE = "Цены должны быть неотрицательными";
    public String MIN_PRICE_EXCEEDS_MAX = "Минимальная цена не может превышать максимальную";

    /**
     * Константы для пользователей.
     */
    public String USERNAME_EMPTY = "Имя пользователя" + CANNOT_BE_EMPTY;
    public String PASSWORD_EMPTY = "Пароль" + CANNOT_BE_EMPTY;

    /**
     * Константы для аудита.
     */
    public String AUDIT_USER_ID_NULL = "Идентификатор пользователя не может быть null";
    public String AUDIT_USERNAME_EMPTY = "Имя пользователя не может быть null или пустым";
    public String ACTION_EMPTY = "Действие не может быть null или пустым";

    /**
     * Константы общих сообщений.
     */
    public String PRODUCT_NOT_FOUND_WITH_ID = "Товар не найден с ID: ";
}