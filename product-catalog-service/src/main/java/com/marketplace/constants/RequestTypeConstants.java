package com.marketplace.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.experimental.UtilityClass;

/**
 * Константы типов запросов.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class RequestTypeConstants {
    public static final String SEARCH_REQ = "ПОИСК";
    public static final String GET_BY_ID_REQ = "ПОЛУЧЕНИЕ_ПО_ID";
    public static final String GET_ALL_REQ = "ПОЛУЧЕНИЕ_ВСЕХ";
    public static final String FILTER_REQ = "ФИЛЬТРАЦИЯ";
    public static final String ADD_REQ = "ДОБАВЛЕНИЕ";
    public static final String UPDATE_REQ = "ОБНОВЛЕНИЕ";
    public static final String DELETE_REQ = "УДАЛЕНИЕ";
}