package com.marketplace.domain.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit-тесты для сервиса кэширования.
 * Проверяют корректность TTL, вытеснения записей и основных операций.
 */
class CacheServiceTests {

    private CacheService<String, String> cache;

    /**
     * Инициализирует кэш с TTL = 100 мс и максимальным размером = 2.
     */
    @BeforeEach
    void setUp() {
        cache = new CacheService<>(100, 2);
    }

    /**
     * Проверяет, что значение сохраняется и извлекается из кэша.
     */
    @Test
    void putValueTest() {
        cache.put("key1", "value1");
        Optional<String> result = cache.get("key1");

        assertThat(result).hasValue("value1");
    }

    /**
     * Проверяет, что метод size() возвращает корректное количество записей.
     */
    @Test
    void putMultipleValuesTest() {
        cache.put("key1", "value1");
        cache.put("key2", "value2");

        assertThat(cache.size()).isEqualTo(2);

        cache.remove("key1");
        assertThat(cache.size()).isEqualTo(1);
    }

    /**
     * Проверяет, что запись автоматически удаляется из кэша по истечении TTL.
     * Используется Thread.sleep для имитации прошедшего времени.
     */
    @Test
    void ttlExpiresTest() throws InterruptedException {
        cache.put("key1", "value1", 50);

        Thread.sleep(60);

        Optional<String> result = cache.get("key1");
        assertThat(result).isEmpty();
    }

    /**
     * Проверяет, что при превышении максимального размера кэша
     * вытесняются записи с наименьшим оставшимся временем жизни.
     */
    @Test
    void exceedMaxSizeTest() {
        cache.put("key1", "value1", 1000);
        cache.put("key2", "value2", 1000);

        cache.put("key3", "value3", 1000);

        assertThat(cache.size()).isEqualTo(2);

        assertThat(cache.get("key3")).hasValue("value3");
    }

    /**
     * Проверяет поведение кэша с максимальным размером 1.
     */
    @Test
    void maxSizeIsOneTest() {
        CacheService<String, String> smallCache = new CacheService<>(1000, 1);

        smallCache.put("key1", "value1");
        smallCache.put("key2", "value2");

        assertThat(smallCache.size()).isEqualTo(1);
        assertThat(smallCache.get("key2")).hasValue("value2");
        assertThat(smallCache.get("key1")).isEmpty();
    }

    /**
     * Проверяет, что удаление записи по ключу работает корректно.
     */
    @Test
    void removeKeyTest() {
        cache.put("key1", "value1");
        cache.remove("key1");

        Optional<String> result = cache.get("key1");
        assertThat(result).isEmpty();
    }

    /**
     * Проверяет, что метод clear() удаляет все записи из кэша.
     */
    @Test
    void clearTest() {
        cache.put("key1", "value1");
        cache.put("key2", "value2");
        cache.clear();

        assertThat(cache.size()).isZero();
    }

    /**
     * Проверяет, что истёкшие записи автоматически удаляются при вызове get().
     */
    @Test
    void getExpiredEntryTest() throws InterruptedException {
        cache.put("key1", "value1", 50);
        Thread.sleep(60);

        Optional<String> result1 = cache.get("key1");
        assertThat(result1).isEmpty();

        Optional<String> result2 = cache.get("key1");
        assertThat(result2).isEmpty();

        assertThat(cache.size()).isZero();
    }

    /**
     * Проверяет комбинированный сценарий: истёкшие записи + превышение размера.
     */
    @Test
    void expiredEntriesAndMaxSizeExceededTest() throws InterruptedException {
        cache.put("key1", "value1", 50);
        cache.put("key2", "value2", 1000);

        Thread.sleep(60);

        cache.put("key3", "value3", 1000);

        assertThat(cache.size()).isEqualTo(2);
        assertThat(cache.get("key1")).isEmpty();
        assertThat(cache.get("key2")).hasValue("value2");
        assertThat(cache.get("key3")).hasValue("value3");
    }
}