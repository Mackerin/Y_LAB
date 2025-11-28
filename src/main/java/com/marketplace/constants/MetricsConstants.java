package com.marketplace.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.experimental.UtilityClass;

/**
 * Константы для ключей системных метрик.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class MetricsConstants {

    /**
     * Ключи верхнего уровня.
     */
    public static final String TOTAL_PRODUCTS = "totalProducts";
    public static final String TOTAL_REQUESTS = "totalRequests";
    public static final String SYSTEM_UPTIME = "systemUptime";
    public static final String PRODUCT_CACHE_SIZE = "productCacheSize";
    public static final String SEARCH_CACHE_SIZE = "searchCacheSize";
    public static final String CACHE_HIT_RATE = "cacheHitRate";
    public static final String REQUEST_COUNTS = "requestCounts";
    public static final String PERFORMANCE = "performance";

    /**
     * Константы типов запросов.
     */
    public static final String SEARCH = "SEARCH";
    public static final String GET_BY_ID = "GET_BY_ID";
    public static final String GET_ALL = "GET_ALL";
    public static final String FILTER = "FILTER";
    public static final String ADD = "ADD";
    public static final String UPDATE = "UPDATE";
    public static final String DELETE = "DELETE";
}