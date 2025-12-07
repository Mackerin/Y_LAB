package com.marketplace.service;

import com.marketplace.service.CacheService;
import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.SoftAssertions.assertSoftly;

@DisplayName("Тесты для CacheService")
class CacheServiceTests {

    private CacheService<String, String> cache;

    @BeforeEach
    void setUp() {
        cache = new CacheService<>(100, 2);
    }

    @Test
    @DisplayName("Значение сохраняется и извлекается из кэша")
    void putValueTest() {
        cache.put("key1", "value1");
        Optional<String> result = cache.get("key1");

        assertThat(result).hasValue("value1");
    }

    @Test
    @DisplayName("Метод size() корректно отражает количество записей в кэше")
    void putMultipleValuesTest() {
        cache.put("key1", "value1");
        cache.put("key2", "value2");

        assertThat(cache.size()).isEqualTo(2);

        cache.remove("key1");
        assertThat(cache.size()).isEqualTo(1);
    }

    @Test
    @DisplayName("Запись автоматически удаляется по истечении TTL")
    void ttlExpiresTest() throws InterruptedException {
        cache.put("key1", "value1", 50);

        Thread.sleep(60);

        Optional<String> result = cache.get("key1");
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("При превышении максимального размера кэша вытесняются старые записи")
    void exceedMaxSizeTest() {
        cache.put("key1", "value1", 1000);
        cache.put("key2", "value2", 1000);
        cache.put("key3", "value3", 1000);

        assertSoftly(softly -> {
            softly.assertThat(cache.size())
                    .as("Размер кэша после вставки трёх записей при maxSize=2")
                    .isEqualTo(2);

            softly.assertThat(cache.get("key3"))
                    .as("Новая запись 'key3' должна присутствовать в кэше")
                    .hasValue("value3");
        });
    }

    @Test
    @DisplayName("Кэш с максимальным размером 1 корректно вытесняет предыдущую запись")
    void maxSizeIsOneTest() {
        CacheService<String, String> smallCache = new CacheService<>(1000, 1);

        smallCache.put("key1", "value1");
        smallCache.put("key2", "value2");

        SoftAssertions softly = new SoftAssertions();

        softly.assertThat(smallCache.size())
                .as("Размер кэша должен быть равен 1")
                .isEqualTo(1);

        softly.assertThat(smallCache.get("key2"))
                .as("Значение по ключу 'key2' должно присутствовать")
                .hasValue("value2");

        softly.assertThat(smallCache.get("key1"))
                .as("Значение по ключу 'key1' должно отсутствовать (кэш переполнен)")
                .isEmpty();

        softly.assertAll();
    }

    @Test
    @DisplayName("Удаление записи по ключу работает корректно")
    void removeKeyTest() {
        cache.put("key1", "value1");
        cache.remove("key1");

        Optional<String> result = cache.get("key1");
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("Метод clear() удаляет все записи из кэша")
    void clearTest() {
        cache.put("key1", "value1");
        cache.put("key2", "value2");
        cache.clear();

        assertThat(cache.size()).isZero();
    }

    @Test
    @DisplayName("Истёкшие записи автоматически удаляются при вызове get()")
    void getExpiredEntryTest() throws InterruptedException {
        cache.put("key1", "value1", 50);
        Thread.sleep(60);

        Optional<String> result1 = cache.get("key1");
        Optional<String> result2 = cache.get("key1");

        assertSoftly(softly -> {
            softly.assertThat(result1)
                    .as("Первый вызов get() для истёкшего ключа 'key1'")
                    .isEmpty();

            softly.assertThat(result2)
                    .as("Повторный вызов get() для истёкшего ключа 'key1'")
                    .isEmpty();

            softly.assertThat(cache.size())
                    .as("Кэш должен быть пуст после истечения срока жизни записи")
                    .isZero();
        });
    }

    @Test
    @DisplayName("Комбинированный сценарий: истёкшие записи + превышение размера кэша")
    void expiredEntriesAndMaxSizeExceededTest() throws InterruptedException {
        cache.put("key1", "value1", 50);
        cache.put("key2", "value2", 1000);

        Thread.sleep(60);

        cache.put("key3", "value3", 1000);

        assertSoftly(softly -> {
            softly.assertThat(cache.size())
                    .as("Размер кэша после добавления третьей записи и истечения TTL у key1")
                    .isEqualTo(2);

            softly.assertThat(cache.get("key1"))
                    .as("Запись 'key1' должна быть удалена из кэша (TTL истёк)")
                    .isEmpty();

            softly.assertThat(cache.get("key2"))
                    .as("Запись 'key2' должна остаться в кэше")
                    .hasValue("value2");

            softly.assertThat(cache.get("key3"))
                    .as("Новая запись 'key3' должна быть добавлена в кэш")
                    .hasValue("value3");
        });
    }
}