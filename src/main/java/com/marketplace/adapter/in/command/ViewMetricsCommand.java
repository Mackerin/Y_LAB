package com.marketplace.adapter.in.command;

import com.marketplace.application.port.in.ProductUseCase;
import com.marketplace.application.port.in.UserUseCase;

import java.util.Map;

import static com.marketplace.constants.ConsoleMessagesConstants.*;
import static com.marketplace.constants.MetricsConstants.*;

/**
 * Команда для отображения системных метрик.
 */
public class ViewMetricsCommand implements MenuCommand {

    private final ProductUseCase productUseCase;
    private final UserUseCase userUseCase;

    /**
     * Конструктор команды.
     *
     * @param productUseCase use case для получения метрик товаров
     * @param userUseCase    use case для получения метрик пользователей
     */
    public ViewMetricsCommand(ProductUseCase productUseCase, UserUseCase userUseCase) {
        this.productUseCase = productUseCase;
        this.userUseCase = userUseCase;
    }

    /**
     * Выполняет отображение системных метрик:
     * выводит общую статистику,
     * данные о производительности, состоянии кэша и количестве операций.
     * Форматирует и группирует информацию.
     */
    @Override
    public void execute() {
        System.out.println(METRICS_HEADER);

        printBasicMetrics();
        Map<String, Object> metrics = productUseCase.getSystemMetrics();
        printPerformanceMetrics(metrics);
        printCacheMetrics(metrics);
        printRequestTimeDetails(metrics);
        printRequestCounts(metrics);
    }

    /**
     * Выводит базовую статистику - общее количество товаров, пользователей и активных пользователей.
     */
    private void printBasicMetrics() {
        System.out.println(BASIC_METRICS_HEADER);
        System.out.println(TOTAL_PRODUCTS_MESSAGE + productUseCase.getTotalProducts());
        System.out.println(TOTAL_USERS + userUseCase.getTotalUsers());
        System.out.println(ACTIVE_USERS + userUseCase.getActiveUsersCount());
    }

    /**
     * Выводит общие метрики производительности системы - общее число обработанных запросов и время непрерывной работы.
     *
     * @param metrics мапа с системными метриками
     */
    private void printPerformanceMetrics(Map<String, Object> metrics) {
        System.out.println(PERFORMANCE_HEADER);
        System.out.println(TOTAL_REQUESTS_MESSAGE + metrics.get(TOTAL_REQUESTS));
        System.out.println(SYSTEM_UPTIME_MESSAGE + metrics.get(SYSTEM_UPTIME));
    }

    /**
     * Выводит информацию о состоянии кэша - размер кэша товаров, поисковых запросов и процент попаданий в кэш.
     *
     * @param metrics мапа с системными метриками
     */
    private void printCacheMetrics(Map<String, Object> metrics) {
        System.out.println(CACHE_HEADER);
        System.out.println(PRODUCT_CACHE_SIZE_MESSAGE + metrics.get(PRODUCT_CACHE_SIZE));
        System.out.println(SEARCH_CACHE_SIZE_MESSAGE + metrics.get(SEARCH_CACHE_SIZE));
        System.out.printf(CACHE_HIT_RATE_MESSAGE, metrics.get(CACHE_HIT_RATE));
    }

    /**
     * Выводит детальную статистику по времени выполнения операций - среднее, максимальное время и количество вызовов
     * для каждого типа операции.
     *
     * @param metrics мапа с системными метриками
     */
    @SuppressWarnings("unchecked")
    private void printRequestTimeDetails(Map<String, Object> metrics) {
        Map<String, Object> performance = (Map<String, Object>) metrics.get(PERFORMANCE);
        if (performance != null && !performance.isEmpty()) {
            System.out.println(REQUEST_TIME_HEADER);

            String[] types = {SEARCH, GET_BY_ID, GET_ALL, FILTER, ADD, UPDATE, DELETE};
            Map<String, String> names = Map.of(
                    SEARCH, "Поиск",
                    GET_BY_ID, "Получение по ID",
                    GET_ALL, "Получение всех",
                    FILTER, "Фильтрация",
                    ADD, "Добавление",
                    UPDATE, "Обновление",
                    DELETE, "Удаление"
            );

            for (String type : types) {
                Object avg = performance.get(type + "_avg");
                Object max = performance.get(type + "_max");
                Object count = performance.get(type + "_count");

                if (avg != null && count != null) {
                    double avgTime = avg instanceof Double ? (Double) avg :
                            avg instanceof Integer ? ((Integer) avg).doubleValue() : 0.0;
                    long maxTime = max instanceof Long ? (Long) max :
                            max instanceof Integer ? ((Integer) max).longValue() : 0L;
                    long cnt = count instanceof Long ? (Long) count :
                            count instanceof Integer ? ((Integer) count).longValue() : 0L;

                    if (cnt > 0) {
                        String name = names.getOrDefault(type, type);
                        System.out.printf("• %s: среднее=%.2f, макс=%d, всего=%d\n", name, avgTime, maxTime, cnt);
                    }
                }
            }
        }
    }

    /**
     * Выводит общее количество выполненных операций по каждому типу действия, исключая операции с нулевым счётчиком.
     *
     * @param metrics мапа с системными метриками
     */
    @SuppressWarnings("unchecked")
    private void printRequestCounts(Map<String, Object> metrics) {
        Map<String, Long> counts = (Map<String, Long>) metrics.get(REQUEST_COUNTS);
        if (counts != null && !counts.isEmpty()) {
            System.out.println(REQUEST_COUNTS_HEADER);
            counts.entrySet().stream()
                    .filter(e -> e.getValue() > 0)
                    .forEach(e -> {
                        String name = Map.of(
                                SEARCH, "Поисков",
                                GET_BY_ID, "Получений по ID",
                                GET_ALL, "Получений всех",
                                FILTER, "Фильтраций",
                                ADD, "Добавлений",
                                UPDATE, "Обновлений",
                                DELETE, "Удалений"
                        ).getOrDefault(e.getKey(), e.getKey());
                        System.out.println("• " + name + ": " + e.getValue());
                    });
        }
    }
}