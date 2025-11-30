package com.marketplace.domain.service;

import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Сервис кэширования с поддержкой TTL и политикой вытеснения на основе срока жизни. Обеспечивает хранение часто
 * запрашиваемых данных в памяти с автоматической очисткой устаревших записей.
 *
 * @param <K> тип ключа кэша
 * @param <V> тип значения кэша
 */
@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
public class CacheService<K, V> {
    private final Map<K, CacheEntry<V>> cache = new ConcurrentHashMap<>();
    private final long defaultTtl;
    private final int maxSize;

    /**
     * Конструктор по умолчанию для создания бинов через Spring. Использует значения по умолчанию, которые будут
     * переопределены в @Bean методах.
     */
    public CacheService() {
        this.defaultTtl = 60000;
        this.maxSize = 100;
    }

    /**
     * Конструктор CacheService с указанным временем жизни и максимальным размером. Используется в @Bean методах
     * конфигурации.
     *
     * @param defaultTtl время жизни записи по умолчанию в миллисекундах
     * @param maxSize    максимальное количество записей в кэше
     */
    public CacheService(long defaultTtl, int maxSize) {
        this.defaultTtl = defaultTtl;
        this.maxSize = maxSize;
    }

    /**
     * Внутренний класс для хранения записей кэша. Содержит значение и временную метку истечения срока действия.
     *
     * @param <V> тип значения записи кэша
     */
    private static class CacheEntry<V> {
        private final V value;
        private final long timestamp;

        /**
         * Конструктор записи кэша с указанным значением и временем истечения.
         *
         * @param value     значение для хранения
         * @param timestamp время истечения срока жизни в миллисекундах
         */
        public CacheEntry(V value, long timestamp) {
            this.value = value;
            this.timestamp = timestamp;
        }

        /**
         * Возвращает сохранённое значение.
         *
         * @return значение записи
         */
        public V getValue() {
            return value;
        }

        /**
         * Возвращает время истечения срока жизни записи.
         *
         * @return временная метка истечения в миллисекундах
         */
        public long getTimestamp() {
            return timestamp;
        }
    }

    /**
     * Сохраняет значение в кэш с временем жизни по умолчанию.
     *
     * @param key   ключ кэша
     * @param value значение для кэширования
     */
    public void put(K key, V value) {
        put(key, value, defaultTtl);
    }

    /**
     * Сохраняет значение в кэш с указанным временем жизни.
     *
     * @param key   ключ кэша
     * @param value значение для кэширования
     * @param ttl   время жизни в миллисекундах
     */
    public void put(K key, V value, long ttl) {
        if (cache.size() >= maxSize) {
            cleanup();
        }
        cache.put(key, new CacheEntry<>(value, System.currentTimeMillis() + ttl));
    }

    /**
     * Получает значение из кэша.
     *
     * @param key ключ кэша
     * @return Optional, содержащий значение, если оно найдено и не истекло
     */
    public Optional<V> get(K key) {
        CacheEntry<V> entry = cache.get(key);
        if (entry != null) {
            if (System.currentTimeMillis() > entry.getTimestamp()) {
                cache.remove(key);
                return Optional.empty();
            }
            return Optional.of(entry.getValue());
        }
        return Optional.empty();
    }

    /**
     * Удаляет значение из кэша по ключу.
     *
     * @param key ключ кэша для удаления
     */
    public void remove(K key) {
        cache.remove(key);
    }

    /**
     * Очищает все записи из кэша.
     */
    public void clear() {
        cache.clear();
    }

    /**
     * Возвращает текущее количество записей в кэше.
     *
     * @return количество записей
     */
    public int size() {
        return cache.size();
    }

    /**
     * Выполняет очистку кэша: удаляет истёкшие записи и, при необходимости,
     * вытесняет записи с наименьшим оставшимся временем жизни для соблюдения ограничения maxSize.
     * Метод вызывается автоматически при достижении максимального размера кэша.
     */
    private void cleanup() {
        long currentTime = System.currentTimeMillis();
        cache.entrySet().removeIf(entry -> currentTime > entry.getValue().getTimestamp());

        if (cache.size() >= maxSize) {
            cache.entrySet().stream()
                    .sorted(Map.Entry.comparingByValue(Comparator.comparing(CacheEntry::getTimestamp)))
                    .limit(cache.size() - maxSize + 1)
                    .forEach(entry -> cache.remove(entry.getKey()));
        }
    }
}