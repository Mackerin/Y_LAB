package com.marketplace.constants;

import lombok.experimental.UtilityClass;

/**
 * Константы, связанные с кэшированием.
 */
@UtilityClass
public class CacheConstants {
    public long PRODUCT_CACHE_TTL_MS = 600_000;
    public int PRODUCT_CACHE_MAX_SIZE = 200;
    public long SEARCH_CACHE_TTL_MS = 300_000;
    public int SEARCH_CACHE_MAX_SIZE = 100;
}