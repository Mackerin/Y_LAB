package com.marketplace.constants;

import lombok.experimental.UtilityClass;

/**
 * Константы типов запросов.
 */
@UtilityClass
public class RequestTypeConstants {
    public String SEARCH_REQ = "ПОИСК";
    public String GET_BY_ID_REQ = "ПОЛУЧЕНИЕ_ПО_ID";
    public String GET_ALL_REQ = "ПОЛУЧЕНИЕ_ВСЕХ";
    public String FILTER_REQ = "ФИЛЬТРАЦИЯ";
    public String ADD_REQ = "ДОБАВЛЕНИЕ";
    public String UPDATE_REQ = "ОБНОВЛЕНИЕ";
    public String DELETE_REQ = "УДАЛЕНИЕ";
}