package com.marketplace.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * Константы, связанные с кэшированием.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class CacheConstants {
    public static final long PRODUCT_CACHE_TTL_MS = 600_000;
    public static final int PRODUCT_CACHE_MAX_SIZE = 200;
    public static final long SEARCH_CACHE_TTL_MS = 300_000;
    public static final int SEARCH_CACHE_MAX_SIZE = 100;
}