package com.marketplace.service;

import com.marketplace.application.port.in.ProductUseCase;
import com.marketplace.application.port.out.ProductRepository;
import com.marketplace.audit.annotation.Auditable;
import com.marketplace.domain.model.Category;
import com.marketplace.domain.model.Product;
import com.marketplace.exceptions.EntityNotFoundException;
import com.marketplace.exceptions.ValidationException;
import com.marketplace.logging.annotation.LogExecutionTime;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import static com.marketplace.constants.CategoryConstants.AVAILABLE_CATEGORIES;
import static com.marketplace.constants.MetricsConstants.*;
import static com.marketplace.constants.RequestTypeConstants.*;
import static com.marketplace.constants.ValidationMessagesConstants.*;

/**
 * Сервис для управления товарами. Обеспечивает полный набор операций CRUD, поиск, фильтрацию, кэширование и сбор метрик.
 * Интегрирован с системой аудита через аннотацию {@link Auditable}.
 */
@Service
@Transactional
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
     * Конструктор сервиса товаров с внедрением зависимостей через Spring. Инициализирует кэши и счётчики метрик.
     *
     * @param productRepository репозиторий для доступа к данным товаров
     * @param searchCache       кэш для результатов поиска
     * @param productCache      кэш для отдельных товаров по ID
     */
    @Autowired
    public ProductService(ProductRepository productRepository,
                          CacheService<String, List<Product>> searchCache,
                          CacheService<Long, Product> productCache) {
        this.productRepository = Objects.requireNonNull(productRepository,
                "ProductRepository не может быть null");
        this.searchCache = Objects.requireNonNull(searchCache,
                "SearchCache не может быть null");
        this.productCache = Objects.requireNonNull(productCache,
                "ProductCache не может быть null");
        initializeMetrics();
    }

    /**
     * Добавляет новый товар в каталог. Метод автоматически логируется в журнале аудита благодаря {@link Auditable}.
     * После сохранения инвалидирует кэш поиска.
     *
     * @param product товар для добавления
     * @return сохранённый товар с присвоенным ID и временными метками
     * @throws ValidationException     если данные товара некорректны
     * @throws EntityNotFoundException если категория товара не существует
     */
    @Auditable(action = "ДОБАВЛЕНИЕ_ПРОДУКТА", entityType = "Product")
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
     * Внутренний метод добавления товара. Устанавливает временные метки и сохраняет товар в репозитории.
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
     * Получает товар по его уникальному идентификатору. Сначала проверяет кэш, при промахе обращается к репозиторию.
     *
     * @param id идентификатор товара
     * @return найденный товар
     * @throws ValidationException     если ID некорректен
     * @throws EntityNotFoundException если товар не найден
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
                    .orElseThrow(() -> new EntityNotFoundException("Товар с ID " + id + " не найден"));
            productCache.put(id, product);
        }

        recordRequest(GET_BY_ID_REQ, System.currentTimeMillis() - startTime);
        return product;
    }

    /**
     * Возвращает список всех доступных категорий товаров.
     *
     * @return неизменяемый список категорий
     */
    @Override
    public List<Category> getAvailableCategories() {
        return new ArrayList<>(AVAILABLE_CATEGORIES);
    }

    /**
     * Получает все товары из каталога.
     *
     * @return список всех товаров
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
     * Обновляет существующий товар в каталоге. Метод автоматически логируется в журнале благодаря {@link Auditable}.
     * После обновления инвалидирует кэш поиска и обновляет кэш по ID.
     *
     * @param product товар с обновлённой информацией
     * @return true, если обновление успешно
     * @throws ValidationException     если данные товара некорректны
     * @throws EntityNotFoundException если товар с указанным ID не существует
     */
    @Auditable(action = "ОБНОВЛЕНИЕ_ПРОДУКТА", entityType = "Product")
    @LogExecutionTime
    @Override
    public boolean updateProduct(Product product) {
        long startTime = System.currentTimeMillis();
        boolean result = updateProductInternal(product);
        recordRequest(UPDATE_REQ, System.currentTimeMillis() - startTime);
        return result;
    }

    /**
     * Внутренний метод обновления товара.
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
        throw new EntityNotFoundException("Товар с ID " + product.getId() + " не найден для обновления");
    }

    /**
     * Удаляет товар из каталога по его идентификатору. Метод автоматически логируется благодаря {@link Auditable}.
     * После удаления инвалидирует кэш поиска и удаляет запись из кэша по ID.
     *
     * @param id идентификатор товара для удаления
     * @return true, если удаление успешно
     * @throws ValidationException если ID некорректен
     */
    @Auditable(action = "УДАЛЕНИЕ_ПРОДУКТА", entityType = "Product")
    @LogExecutionTime
    @Override
    public boolean deleteProduct(Long id) {
        long startTime = System.currentTimeMillis();
        boolean result = deleteProductInternal(id);
        recordRequest(DELETE_REQ, System.currentTimeMillis() - startTime);
        return result;
    }

    /**
     * Внутренний метод удаления товара.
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
     * Выполняет поиск товаров по ключевому слову в названии, описании, бренде и категории. Результаты кэшируются для
     * ускорения повторных запросов.
     *
     * @param keyword ключевое слово для поиска
     * @return список товаров, соответствующих запросу
     * @throws ValidationException если ключевое слово пусто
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
     * Находит товары по названию бренда (регистронезависимо). Результаты кэшируются.
     *
     * @param brand название бренда
     * @return список товаров указанного бренда
     * @throws ValidationException если бренд пуст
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
     * Находит товары по объекту категории. Результаты кэшируются.
     *
     * @param category объект категории
     * @return список товаров в указанной категории
     * @throws ValidationException если категория null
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
     * Находит товары по идентификатору категории. Перед поиском проверяет существование категории в списке доступных.
     * Результаты кэшируются.
     *
     * @param categoryId идентификатор категории
     * @return список товаров в указанной категории
     * @throws ValidationException     если ID <= 0
     * @throws EntityNotFoundException если категория не существует
     */
    @LogExecutionTime
    @Override
    public List<Product> findByCategoryId(Long categoryId) {
        long startTime = System.currentTimeMillis();

        if (categoryId == null || categoryId <= 0) {
            throw new ValidationException("ID категории должен быть положительным числом");
        }

        boolean categoryExists = getAvailableCategories().stream()
                .anyMatch(cat -> cat.getId().equals(categoryId));
        if (!categoryExists) {
            throw new EntityNotFoundException("Категория с ID " + categoryId + " не найдена");
        }

        String key = "category:" + categoryId;
        List<Product> result = getCachedOrCompute(key, () -> productRepository.findByCategoryId(categoryId));
        recordRequest(FILTER_REQ, System.currentTimeMillis() - startTime);
        return result;
    }

    /**
     * Находит товары в заданном ценовом диапазоне (включительно). Результаты кэшируются.
     *
     * @param minPrice минимальная цена ( >= 0)
     * @param maxPrice максимальная цена ( >= minPrice)
     * @return список товаров в ценовом диапазоне
     * @throws ValidationException если диапазон некорректен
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
     * Возвращает результат из кэша или вычисляет его с помощью поставщика и сохраняет в кэш.
     *
     * @param cacheKey ключ для кэширования
     * @param supplier поставщик данных (вызывается при промахе кэша)
     * @return список товаров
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
     * Инвалидирует весь кэш поисковых запросов. Вызывается при изменении данных.
     */
    private void invalidateSearchCache() {
        searchCache.clear();
    }

    /**
     * Возвращает общее количество товаров в каталоге.
     *
     * @return число товаров
     */
    @LogExecutionTime
    @Override
    public int getTotalProducts() {
        return Math.toIntExact(productRepository.count());
    }

    /**
     * Формирует и возвращает комплексные системные метрики:
     * - количество товаров,
     * - общее число запросов,
     * - время работы,
     * - статистику кэша,
     * - счётчики по типам запросов,
     * - производительность (среднее, min, max время выполнения).
     *
     * @return мапа с ключами метрик и их значениями
     */
    @LogExecutionTime
    @Override
    public Map<String, Object> getSystemMetrics() {
        Map<String, Object> metrics = new LinkedHashMap<>();
        addBasicMetrics(metrics);
        addCacheMetrics(metrics);
        addRequestMetrics(metrics);
        return metrics;
    }

    /**
     * Добавляет базовые метрики - общее число товаров, запросов и время работы системы.
     */
    private void addBasicMetrics(Map<String, Object> metrics) {
        metrics.put(TOTAL_PRODUCTS, getTotalProducts());
        metrics.put(TOTAL_REQUESTS, totalRequests.get());
        metrics.put(SYSTEM_UPTIME, formatUptime(System.currentTimeMillis() - startupTime));
    }

    /**
     * Добавляет метрики, связанные с кэшированием - размеры кэшей и hit rate.
     */
    private void addCacheMetrics(Map<String, Object> metrics) {
        long hits = cacheHits.get();
        long misses = cacheMisses.get();
        double hitRate = (hits + misses == 0) ? 0.0 : (double) hits / (hits + misses) * 100;
        metrics.put(PRODUCT_CACHE_SIZE, productCache.size());
        metrics.put(SEARCH_CACHE_SIZE, searchCache.size());
        metrics.put(CACHE_HIT_RATE, hitRate);
    }

    /**
     * Добавляет статистику по типам запросов - счётчики и производительность.
     */
    private void addRequestMetrics(Map<String, Object> metrics) {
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
    }

    /**
     * Фиксирует выполнение запроса заданного типа и его длительность. Обновляет счётчики метрик, и сохраняет время для
     * расчёта производительности.
     *
     * @param type     тип запроса
     * @param duration длительность выполнения в миллисекундах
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
     * Валидирует объект товара на корректность заполнения.
     *
     * @param p товар для валидации
     * @throws ValidationException если товар или его поля некорректны
     */
    private void validateProduct(Product p) {
        if (p == null) throw new ValidationException(PRODUCT_NULL);
        if (isEmpty(p.getName())) throw new ValidationException(PRODUCT_NAME_EMPTY);
        if (p.getPrice() == null || p.getPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new ValidationException(PRICE_NEGATIVE);
        }
        if (p.getStockQuantity() == null || p.getStockQuantity() < 0) {
            throw new ValidationException(STOCK_NEGATIVE);
        }
        if (p.getCategory() == null) throw new ValidationException(CATEGORY_NULL);
    }

    /**
     * Валидирует идентификатор товара.
     *
     * @param id идентификатор товара
     * @throws ValidationException если ID <= 0 или null
     */
    private void validateProductId(Long id) {
        if (id == null || id <= 0) throw new ValidationException(ID_MUST_BE_POSITIVE);
    }

    /**
     * Валидирует ключевое слово для поиска.
     *
     * @param kw ключевое слово
     * @throws ValidationException если пусто
     */
    private void validateSearchKeyword(String kw) {
        if (isEmpty(kw)) throw new ValidationException(SEARCH_KEYWORD_EMPTY);
    }

    /**
     * Валидирует название бренда.
     *
     * @param brand бренд
     * @throws ValidationException если пусто
     */
    private void validateBrand(String brand) {
        if (isEmpty(brand)) throw new ValidationException(BRAND_EMPTY);
    }

    /**
     * Валидирует объект категории.
     *
     * @param cat категория
     * @throws ValidationException если null
     */
    private void validateCategory(Category cat) {
        if (cat == null) throw new ValidationException(CATEGORY_NULL);
    }

    /**
     * Валидирует ценовой диапазон.
     *
     * @param min минимальная цена
     * @param max максимальная цена
     * @throws ValidationException если диапазон некорректен
     */
    private void validatePriceRange(BigDecimal min, BigDecimal max) {
        if (min == null || max == null) {
            throw new ValidationException(PRICE_RANGE_NULL);
        }
        if (min.compareTo(BigDecimal.ZERO) < 0 || max.compareTo(BigDecimal.ZERO) < 0) {
            throw new ValidationException(PRICES_MUST_BE_NON_NEGATIVE);
        }
        if (min.compareTo(max) > 0) {
            throw new ValidationException(MIN_PRICE_EXCEEDS_MAX);
        }
    }

    /**
     * Проверяет, является ли строка пустой или null.
     *
     * @param s строка для проверки
     * @return true, если строка пуста или null
     */
    private boolean isEmpty(String s) {
        return s == null || s.trim().isEmpty();
    }

    /**
     * Преобразует длительность в миллисекундах в формат "Xh Ym Zs".
     *
     * @param ms длительность в миллисекундах
     * @return строка вида "1h 30m 45s"
     */
    private String formatUptime(long ms) {
        long seconds = ms / 1000;
        return String.format("%dh %dm %ds", seconds / 3600, (seconds % 3600) / 60, seconds % 60);
    }

    /**
     * Функциональный интерфейс для ленивого вычисления списка товаров.
     */
    @FunctionalInterface
    private interface Supplier<T> {
        T get();
    }

    /**
     * Инициализирует счётчики и списки времени для всех типов запросов.
     */
    private void initializeMetrics() {
        String[] types = {SEARCH_REQ, GET_BY_ID_REQ, GET_ALL_REQ, FILTER_REQ, ADD_REQ, UPDATE_REQ, DELETE_REQ};
        for (String type : types) {
            requestCounters.put(type, new AtomicLong(0));
            requestTimes.put(type, new ArrayList<>());
        }
    }
}