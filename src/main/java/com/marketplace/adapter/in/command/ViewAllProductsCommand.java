package com.marketplace.adapter.in.command;

import com.marketplace.application.port.in.ProductUseCase;
import com.marketplace.domain.model.Product;

import java.util.List;
import java.util.function.Consumer;

import static com.marketplace.constants.ConsoleMessagesConstants.ALL_PRODUCTS_HEADER;

/**
 * Команда для отображения всех товаров в каталоге.
 */
public class ViewAllProductsCommand implements MenuCommand {

    private final ProductUseCase productUseCase;
    private final Consumer<List<Product>> displayFunction;

    /**
     * Создаёт экземпляр команды отображения всех товаров.
     *
     * @param productUseCase  use case для получения списка товаров
     * @param displayFunction функция, используемая для вывода списка товаров в консоль
     */
    public ViewAllProductsCommand(ProductUseCase productUseCase,
                                  Consumer<List<Product>> displayFunction) {
        this.productUseCase = productUseCase;
        this.displayFunction = displayFunction;
    }

    /**
     * Выполняет получение всех товаров через use case и отображает их в консоли.
     */
    @Override
    public void execute() {
        System.out.println(ALL_PRODUCTS_HEADER);
        List<Product> products = productUseCase.getAllProducts();
        displayFunction.accept(products);
    }
}