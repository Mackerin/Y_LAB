package com.marketplace.adapter.in.command;

import com.marketplace.application.port.in.ProductUseCase;
import com.marketplace.domain.model.Product;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import static com.marketplace.constants.ConsoleMessagesConstants.*;

/**
 * Команда для поиска товаров по ключевому слову.
 */
public class SearchProductsCommand implements MenuCommand {

    private final ProductUseCase productUseCase;
    private final Consumer<List<Product>> displayFunction;
    private final Function<String, String> promptFunction;

    /**
     * Конструктор команды.
     *
     * @param productUseCase  use case для поиска товаров
     * @param displayFunction функция отображения результатов
     * @param promptFunction  функция запроса ввода от пользователя
     */
    public SearchProductsCommand(ProductUseCase productUseCase,
                                 Consumer<List<Product>> displayFunction,
                                 Function<String, String> promptFunction) {
        this.productUseCase = productUseCase;
        this.displayFunction = displayFunction;
        this.promptFunction = promptFunction;
    }

    /**
     * Выполняет поиск товаров по ключевому слову.
     * Запрашивает у пользователя поисковый запрос, проверяет его корректность и отображает результаты.
     * При пустом вводе выводится сообщение об ошибке.
     */
    @Override
    public void execute() {
        System.out.println(SEARCH_HEADER);
        String keyword = promptFunction.apply(PROMPT_SEARCH_KEYWORD);

        if (keyword == null || keyword.trim().isEmpty()) {
            System.out.println(INVALID_KEYWORD);
            return;
        }

        List<Product> results = productUseCase.searchProducts(keyword);
        displayFunction.accept(results);
    }
}