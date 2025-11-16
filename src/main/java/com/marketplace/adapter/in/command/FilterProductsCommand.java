package com.marketplace.adapter.in.command;

import com.marketplace.application.port.in.ProductUseCase;
import com.marketplace.domain.model.Product;
import com.marketplace.domain.model.Category;

import java.math.BigDecimal;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

import static com.marketplace.constants.ConsoleMessagesConstants.*;

/**
 * Команда для фильтрации товаров по категории, бренду и цене.
 */
public class FilterProductsCommand implements MenuCommand {

    private final ProductUseCase productUseCase;
    private final BiConsumer<List<Product>, String> displayFilterResults;
    private final Function<String, String> promptFunction;

    /**
     * Создаёт команду фильтрации товаров.
     *
     * @param productUseCase       use case для выполнения фильтрации
     * @param displayFilterResults функция для отображения результатов фильтрации
     * @param promptFunction       функция для получения ввода от пользователя
     */
    public FilterProductsCommand(ProductUseCase productUseCase,
                                 BiConsumer<List<Product>, String> displayFilterResults,
                                 Function<String, String> promptFunction) {
        this.productUseCase = productUseCase;
        this.displayFilterResults = displayFilterResults;
        this.promptFunction = promptFunction;
    }

    /**
     * Запускает процесс фильтрации - выводит меню выбора типа фильтрации
     * и обрабатывает выбор пользователя.
     */
    @Override
    public void execute() {
        System.out.println(FILTER_HEADER);
        System.out.println(FILTER_BY_CATEGORY);
        System.out.println(FILTER_BY_BRAND);
        System.out.println(FILTER_BY_PRICE);

        try {
            int choice = Integer.parseInt(promptFunction.apply(PROMPT_FILTER_TYPE));
            switch (choice) {
                case 1 -> filterByCategory();
                case 2 -> filterByBrand();
                case 3 -> filterByPriceRange();
                default -> System.out.println(INVALID_FILTER_CHOICE);
            }
        } catch (NumberFormatException e) {
            System.out.println(INVALID_INPUT);
        }
    }

    /**
     * Фильтрует товары по выбранной категории.
     * Показывает список доступных категорий, запрашивает ID и отображает результат.
     */
    private void filterByCategory() {
        System.out.println(CATEGORIES_HEADER);
        productUseCase.getAvailableCategories()
                .forEach(cat -> System.out.println(cat.getId() + ". " + cat.getName()));

        try {
            Long categoryId = Long.parseLong(promptFunction.apply(PROMPT_CATEGORY_ID));
            List<Product> products = productUseCase.findByCategoryId(categoryId);
            String categoryName = productUseCase.getAvailableCategories().stream()
                    .filter(cat -> cat.getId().equals(categoryId))
                    .findFirst()
                    .map(Category::getName)
                    .orElse("Неизвестная");
            displayFilterResults.accept(products, "Категория: " + categoryName);
        } catch (NumberFormatException e) {
            System.out.println(INVALID_INPUT);
        } catch (IllegalArgumentException e) {
            System.out.println(INVALID_CATEGORY_ID);
        }
    }

    /**
     * Фильтрует товары по бренду.
     * Запрашивает название бренда у пользователя и отображает результаты.
     */
    private void filterByBrand() {
        String brand = promptFunction.apply(PROMPT_BRAND);
        if (brand == null || brand.trim().isEmpty()) {
            System.out.println(INVALID_BRAND);
            return;
        }
        List<Product> products = productUseCase.findByBrand(brand);
        displayFilterResults.accept(products, "Бренд: " + brand);
    }

    /**
     * Фильтрует товары по диапазону цен.
     * Запрашивает минимальную и максимальную цену, проверяет корректность
     * и отображает подходящие товары.
     */
    private void filterByPriceRange() {
        try {
            String minStr = promptFunction.apply(PROMPT_MIN_PRICE).trim();
            String maxStr = promptFunction.apply(PROMPT_MAX_PRICE).trim();

            BigDecimal min = new BigDecimal(minStr);
            BigDecimal max = new BigDecimal(maxStr);

            if (min.compareTo(BigDecimal.ZERO) < 0 ||
                    max.compareTo(BigDecimal.ZERO) < 0 ||
                    min.compareTo(max) > 0) {
                System.out.println(INVALID_PRICE_RANGE);
                return;
            }

            List<Product> products = productUseCase.findByPriceRange(min, max);
            displayFilterResults.accept(products, String.format("Цена: %s - %s", min, max));
        } catch (NumberFormatException e) {
            System.out.println("Неверный ввод цены.");
        }
    }
}