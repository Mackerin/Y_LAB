package com.marketplace.constants;

import lombok.experimental.UtilityClass;

/**
 * Константы для ключей системных метрик.
 */
@UtilityClass
public class MetricsConstants {

    /**
     * Ключи верхнего уровня.
     */
    public String TOTAL_PRODUCTS = "totalProducts";
    public String TOTAL_REQUESTS = "totalRequests";
    public String SYSTEM_UPTIME = "systemUptime";
    public String PRODUCT_CACHE_SIZE = "productCacheSize";
    public String SEARCH_CACHE_SIZE = "searchCacheSize";
    public String CACHE_HIT_RATE = "cacheHitRate";
    public String REQUEST_COUNTS = "requestCounts";
    public String PERFORMANCE = "performance";

    /**
     * Константы типов запросов.
     */
    public String SEARCH = "SEARCH";
    public String GET_BY_ID = "GET_BY_ID";
    public String GET_ALL = "GET_ALL";
    public String FILTER = "FILTER";
    public String ADD = "ADD";
    public String UPDATE = "UPDATE";
    public String DELETE = "DELETE";
}