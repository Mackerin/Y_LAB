package com.marketplace.domain.service;

import com.marketplace.annotation.Auditable;
import com.marketplace.annotation.LogExecutionTime;
import com.marketplace.application.port.in.ProductUseCase;
import com.marketplace.application.port.out.ProductRepository;
import com.marketplace.domain.model.Product;
import com.marketplace.domain.model.Category;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import static com.marketplace.constants.CacheConstants.*;
import static com.marketplace.constants.CategoryConstants.AVAILABLE_CATEGORIES;
import static com.marketplace.constants.MetricsConstants.*;
import static com.marketplace.constants.RequestTypeConstants.*;
import static com.marketplace.constants.ValidationMessagesConstants.*;

/**
 * Доменный сервис для бизнес-логики, связанной с товарами.
 * Реализует интерфейс ProductUseCase и содержит основные бизнес-правила с кэшированием и метриками.
 */
public class ProductService implements ProductUseCase {

    private final ProductRepository productRepository;
    private final CacheService<String, List<Product>> searchCache;
    private final CacheService<Long, Product> productCache;
    private final Map<String, AtomicLong> requestCounters = new ConcurrentHashMap<>();
    private final Map<String, List<Long>> requestTimes = new ConcurrentHashMap<>();
    private final AtomicLong totalRequests = new AtomicLong(0);
    private final AtomicLong cacheHits = new AtomicLong(0);
    private final AtomicLong cacheMisses = new AtomicLong(0);
    private final long startupTime = System.currentTimeMillis();

    /**
     * Конструктор ProductService с зависимостью от репозитория товаров.
     *
     * @param productRepository реализация репозитория товаров
     * @throws NullPointerException если репозиторий равен null
     */
    public ProductService(ProductRepository productRepository) {
        this.productRepository = Objects.requireNonNull(productRepository,
                "ProductRepository не может быть null");
        this.productCache = new CacheService<>(PRODUCT_CACHE_TTL_MS, PRODUCT_CACHE_MAX_SIZE);
        this.searchCache = new CacheService<>(SEARCH_CACHE_TTL_MS, SEARCH_CACHE_MAX_SIZE);
        initializeMetrics();
    }

    /**
     * Инициализирует счётчики и хранилища для сбора метрик по типам запросов.
     */
    private void initializeMetrics() {
        String[] types = {SEARCH_REQ, GET_BY_ID_REQ, GET_ALL_REQ, FILTER_REQ, ADD_REQ, UPDATE_REQ, DELETE_REQ};
        for (String type : types) {
            requestCounters.put(type, new AtomicLong(0));
            requestTimes.put(type, new ArrayList<>());
        }
    }

    /**
     * {@inheritDoc}
     */
    @Auditable(action = "ДОБАВЛЕНИЕ_ТОВАРА")
    @LogExecutionTime
    @Override
    public Product addProduct(Product product) {
        long startTime = System.currentTimeMillis();
        Product result = addProductInternal(product);
        long duration = System.currentTimeMillis() - startTime;

        recordRequest(ADD_REQ, duration);
        return result;
    }

    /**
     * Выполняет внутреннюю логику добавления товара: валидацию, установку временных меток,
     * сохранение в репозиторий и обновление кэшей.
     *
     * @param product товар для добавления
     * @return сохранённый товар с присвоенным ID и временными метками
     * @throws IllegalArgumentException при нарушении правил валидации
     */
    private Product addProductInternal(Product product) {
        validateProduct(product);
        LocalDateTime now = LocalDateTime.now();
        product.setCreatedAt(now);
        product.setUpdatedAt(now);
        Product saved = productRepository.save(product);
        productCache.put(saved.getId(), saved);
        invalidateSearchCache();
        return saved;
    }

    /**
     * {@inheritDoc}
     */
    @LogExecutionTime
    @Override
    public Product getProductById(Long id) {
        long startTime = System.currentTimeMillis();
        validateProductId(id);

        Optional<Product> cached = productCache.get(id);
        Product product;
        if (cached.isPresent()) {
            cacheHits.incrementAndGet();
            product = cached.get();
        } else {
            cacheMisses.incrementAndGet();
            product = productRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException(PRODUCT_NOT_FOUND_WITH_ID + id));
            productCache.put(id, product);
        }

        recordRequest(GET_BY_ID_REQ, System.currentTimeMillis() - startTime);
        return product;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<Category> getAvailableCategories() {
        return new ArrayList<>(AVAILABLE_CATEGORIES);
    }

    /**
     * {@inheritDoc}
     */
    @LogExecutionTime
    @Override
    public List<Product> getAllProducts() {
        long startTime = System.currentTimeMillis();
        List<Product> products = productRepository.findAll();
        recordRequest(GET_ALL_REQ, System.currentTimeMillis() - startTime);
        return products;
    }

    /**
     * {@inheritDoc}
     */
    @Auditable(action = "ОБНОВЛЕНИЕ_ТОВАРА")
    @LogExecutionTime
    @Override
    public boolean updateProduct(Product product) {
        long startTime = System.currentTimeMillis();
        boolean result = updateProductInternal(product);
        recordRequest(UPDATE_REQ, System.currentTimeMillis() - startTime);
        return result;
    }

    /**
     * Выполняет внутреннюю логику обновления товара: валидацию, обновление временной метки,
     * сохранение и обновление кэшей.
     *
     * @param product товар для обновления
     * @return true, если товар был успешно обновлён; false, если товар не найден
     * @throws IllegalArgumentException при нарушении правил валидации
     */
    private boolean updateProductInternal(Product product) {
        validateProduct(product);
        validateProductId(product.getId());

        if (productRepository.findById(product.getId()).isPresent()) {
            product.setUpdatedAt(LocalDateTime.now());
            productRepository.save(product);
            productCache.put(product.getId(), product);
            invalidateSearchCache();
            return true;
        }
        return false;
    }

    /**
     * {@inheritDoc}
     */
    @Auditable(action = "УДАЛЕНИЕ_ТОВАРА")
    @LogExecutionTime
    @Override
    public boolean deleteProduct(Long id) {
        long startTime = System.currentTimeMillis();
        boolean result = deleteProductInternal(id);
        recordRequest(DELETE_REQ, System.currentTimeMillis() - startTime);
        return result;
    }

    /**
     * Выполняет внутреннюю логику удаления товара: валидацию ID, удаление из репозитория
     * и обновление соответствующих записей в кэше.
     *
     * @param id идентификатор товара для удаления
     * @return true, если товар был успешно удалён; false, если товар не найден
     * @throws IllegalArgumentException если ID недопустим
     */
    private boolean deleteProductInternal(Long id) {
        validateProductId(id);
        boolean deleted = productRepository.deleteById(id);
        if (deleted) {
            productCache.remove(id);
            invalidateSearchCache();
        }
        return deleted;
    }

    /**
     * {@inheritDoc}
     */
    @LogExecutionTime
    @Override
    public List<Product> searchProducts(String keyword) {
        long startTime = System.currentTimeMillis();
        validateSearchKeyword(keyword);

        String key = "search:" + keyword.toLowerCase().trim();
        List<Product> result = getCachedOrCompute(key, () -> productRepository.searchByKeyword(keyword));
        recordRequest(SEARCH_REQ, System.currentTimeMillis() - startTime);
        return result;
    }

    /**
     * {@inheritDoc}
     */
    @LogExecutionTime
    @Override
    public List<Product> findByBrand(String brand) {
        long startTime = System.currentTimeMillis();
        validateBrand(brand);

        String key = "brand:" + brand.toLowerCase().trim();
        List<Product> result = getCachedOrCompute(key, () -> productRepository.findByBrand(brand));
        recordRequest(FILTER_REQ, System.currentTimeMillis() - startTime);
        return result;
    }

    /**
     * {@inheritDoc}
     */
    @LogExecutionTime
    @Override
    public List<Product> findByCategory(Category category) {
        long startTime = System.currentTimeMillis();
        validateCategory(category);

        String key = "category:" + category.getId();
        List<Product> result = getCachedOrCompute(key, () -> productRepository.findByCategory(category));
        recordRequest(FILTER_REQ, System.currentTimeMillis() - startTime);
        return result;
    }

    /**
     * Находит категорию по её идентификатору.
     *
     * @param categoryId идентификатор категории
     * @return категория, если найдена
     * @throws IllegalArgumentException если категория с указанным ID не существует
     */
    private Category findCategoryById(Long categoryId) {
        if (categoryId == null || categoryId <= 0) {
            throw new IllegalArgumentException("ID категории должен быть положительным числом");
        }
        return getAvailableCategories().stream()
                .filter(cat -> cat.getId().equals(categoryId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Категория с ID " + categoryId + " не найдена"));
    }

    /**
     * {@inheritDoc}
     */
    @LogExecutionTime
    @Override
    public List<Product> findByCategoryId(Long categoryId) {
        long startTime = System.currentTimeMillis();
        Category category = findCategoryById(categoryId);
        String key = "category:" + categoryId;
        List<Product> result = getCachedOrCompute(key, () -> productRepository.findByCategory(category));
        recordRequest(FILTER_REQ, System.currentTimeMillis() - startTime);
        return result;
    }

    /**
     * {@inheritDoc}
     */
    @LogExecutionTime
    @Override
    public List<Product> findByPriceRange(BigDecimal minPrice, BigDecimal maxPrice) {
        long startTime = System.currentTimeMillis();
        validatePriceRange(minPrice, maxPrice);

        String key = String.format("price:%.2f-%.2f", minPrice, maxPrice);
        List<Product> result = getCachedOrCompute(key, () -> productRepository.findByPriceRange(minPrice, maxPrice));
        recordRequest(FILTER_REQ, System.currentTimeMillis() - startTime);
        return result;
    }

    /**
     * Получает результат из кэша по ключу или вычисляет его с помощью поставщика,
     * если запись отсутствует или устарела.
     *
     * @param cacheKey ключ для поиска в кэше
     * @param supplier функция для вычисления результата при отсутствии в кэше
     * @return результат поиска или фильтрации
     */
    private List<Product> getCachedOrCompute(String cacheKey, Supplier<List<Product>> supplier) {
        Optional<List<Product>> cached = searchCache.get(cacheKey);
        if (cached.isPresent()) {
            cacheHits.incrementAndGet();
            return cached.get();
        } else {
            cacheMisses.incrementAndGet();
            List<Product> result = supplier.get();
            searchCache.put(cacheKey, result);
            return result;
        }
    }

    /**
     * Очищает весь кэш поисковых запросов для обеспечения согласованности данных
     * после изменений в каталоге товаров.
     */
    private void invalidateSearchCache() {
        searchCache.clear();
    }

    /**
     * {@inheritDoc}
     */
    @LogExecutionTime
    @Override
    public int getTotalProducts() {
        return Math.toIntExact(productRepository.count());
    }

    /**
     * {@inheritDoc}
     */
    @LogExecutionTime
    @Override
    public Map<String, Object> getSystemMetrics() {
        Map<String, Object> metrics = new LinkedHashMap<>();

        metrics.put(TOTAL_PRODUCTS, getTotalProducts());
        metrics.put(TOTAL_REQUESTS, totalRequests.get());
        metrics.put(SYSTEM_UPTIME, formatUptime(System.currentTimeMillis() - startupTime));

        long hits = cacheHits.get();
        long misses = cacheMisses.get();
        double hitRate = (hits + misses == 0) ? 0.0 : (double) hits / (hits + misses) * 100;
        metrics.put(PRODUCT_CACHE_SIZE, productCache.size());
        metrics.put(SEARCH_CACHE_SIZE, searchCache.size());
        metrics.put(CACHE_HIT_RATE, hitRate);

        Map<String, Long> counts = new HashMap<>();
        requestCounters.forEach((type, counter) -> counts.put(type, counter.get()));
        metrics.put(REQUEST_COUNTS, counts);

        Map<String, Object> perf = new HashMap<>();
        requestTimes.forEach((type, times) -> {
            if (!times.isEmpty()) {
                double avg = times.stream().mapToLong(Long::longValue).average().orElse(0.0);
                long max = times.stream().mapToLong(Long::longValue).max().orElse(0L);
                long min = times.stream().mapToLong(Long::longValue).min().orElse(0L);
                perf.put(type + "_avg", avg);
                perf.put(type + "_max", max);
                perf.put(type + "_min", min);
                perf.put(type + "_count", (long) times.size());
            }
        });
        metrics.put(PERFORMANCE, perf);

        return metrics;
    }

    /**
     * Регистрирует выполненный запрос для сбора метрик: увеличивает счётчики
     * и сохраняет время выполнения для последующего анализа производительности.
     *
     * @param type     тип запроса (например, "ПОИСК", "ДОБАВЛЕНИЕ")
     * @param duration время выполнения запроса в миллисекундах
     */
    private void recordRequest(String type, long duration) {
        totalRequests.incrementAndGet();
        requestCounters.get(type).incrementAndGet();

        List<Long> times = requestTimes.get(type);
        if (times != null) {
            if (times.size() >= 100) times.remove(0);
            times.add(duration);
        }
    }

    /**
     * Проверяет корректность товара.
     *
     * @param p товар для проверки
     * @throws IllegalArgumentException при нарушении бизнес-правил
     */
    private void validateProduct(Product p) {
        if (p == null) throw new IllegalArgumentException(PRODUCT_NULL);
        if (isEmpty(p.getName())) throw new IllegalArgumentException(PRODUCT_NAME_EMPTY);
        if (p.getPrice() == null || p.getPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(PRICE_NEGATIVE);
        }
        if (p.getStockQuantity() == null || p.getStockQuantity() < 0) {
            throw new IllegalArgumentException(STOCK_NEGATIVE);
        }
        if (p.getCategory() == null) throw new IllegalArgumentException(CATEGORY_NULL);
    }

    /**
     * Проверяет корректность идентификатора товара.
     *
     * @param id идентификатор для проверки
     * @throws IllegalArgumentException если ID недопустим
     */
    private void validateProductId(Long id) {
        if (id == null || id <= 0) throw new IllegalArgumentException(ID_MUST_BE_POSITIVE);
    }

    /**
     * Проверяет корректность ключевого слова для поиска.
     *
     * @param kw ключевое слово
     * @throws IllegalArgumentException если ключевое слово пустое
     */
    private void validateSearchKeyword(String kw) {
        if (isEmpty(kw)) throw new IllegalArgumentException(SEARCH_KEYWORD_EMPTY);
    }

    /**
     * Проверяет корректность бренда.
     *
     * @param brand бренд
     * @throws IllegalArgumentException если бренд пустой
     */
    private void validateBrand(String brand) {
        if (isEmpty(brand)) throw new IllegalArgumentException(BRAND_EMPTY);
    }

    /**
     * Проверяет корректность категории.
     *
     * @param cat категория
     * @throws IllegalArgumentException если категория null
     */
    private void validateCategory(Category cat) {
        if (cat == null) throw new IllegalArgumentException(CATEGORY_NULL);
    }

    /**
     * Проверяет корректность диапазона цен.
     *
     * @param min минимальная цена
     * @param max максимальная цена
     * @throws IllegalArgumentException при нарушении ограничений
     */
    private void validatePriceRange(BigDecimal min, BigDecimal max) {
        if (min == null || max == null) {
            throw new IllegalArgumentException(PRICE_RANGE_NULL);
        }
        if (min.compareTo(BigDecimal.ZERO) < 0 || max.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(PRICES_MUST_BE_NON_NEGATIVE);
        }
        if (min.compareTo(max) > 0) {
            throw new IllegalArgumentException(MIN_PRICE_EXCEEDS_MAX);
        }
    }

    /**
     * Проверяет, является ли строка пустой или null.
     *
     * @param s строка для проверки
     * @return true, если строка пустая или null
     */
    private boolean isEmpty(String s) {
        return s == null || s.trim().isEmpty();
    }

    /**
     * Форматирует время работы системы.
     *
     * @param ms время в миллисекундах
     * @return строка вида "1h 30m 45s"
     */
    private String formatUptime(long ms) {
        long seconds = ms / 1000;
        return String.format("%dh %dm %ds", seconds / 3600, (seconds % 3600) / 60, seconds % 60);
    }

    /**
     * Функциональный интерфейс для отложенного вычисления значения.
     * Используется для ленивой загрузки данных в кэш.
     *
     * @param <T> тип результата вычисления
     */
    @FunctionalInterface
    private interface Supplier<T> {
        /**
         * Вычисляет и возвращает значение.
         *
         * @return результат вычисления
         */
        T get();
    }
}