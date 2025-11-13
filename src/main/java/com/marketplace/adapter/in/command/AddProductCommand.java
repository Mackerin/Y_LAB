package com.marketplace.adapter.in.command;

import com.marketplace.application.port.in.ProductUseCase;
import com.marketplace.application.port.in.UserUseCase;
import com.marketplace.application.port.in.AuditUseCase;
import com.marketplace.domain.model.Product;
import com.marketplace.domain.model.Category;

import java.util.function.Function;

import static com.marketplace.constants.ConsoleMessagesConstants.*;

/**
 * Команда для добавления нового товара в каталог.
 */
public class AddProductCommand implements MenuCommand {

    private final ProductUseCase productUseCase;
    private final AuditUseCase auditUseCase;
    private final UserUseCase userUseCase;
    private final Function<String, String> promptFunction;

    /**
     * Конструктор команды.
     *
     * @param productUseCase use case для работы с товарами
     * @param auditUseCase   use case для аудита
     * @param userUseCase    use case для пользователей
     * @param promptFunction функция запроса ввода
     */
    public AddProductCommand(ProductUseCase productUseCase,
                             AuditUseCase auditUseCase,
                             UserUseCase userUseCase,
                             Function<String, String> promptFunction) {
        this.productUseCase = productUseCase;
        this.auditUseCase = auditUseCase;
        this.userUseCase = userUseCase;
        this.promptFunction = promptFunction;
    }

    /**
     * Выполняет добавление нового товара:
     * запрашивает у пользователя данные товара, проверяет корректность категории,
     * сохраняет товар и записывает событие в журнал аудита.
     */
    @Override
    public void execute() {
        System.out.println(ADD_PRODUCT_HEADER);

        try {
            String name = promptFunction.apply(PROMPT_PRODUCT_NAME);
            String description = promptFunction.apply(PROMPT_DESCRIPTION);
            Double price = Double.parseDouble(promptFunction.apply(PROMPT_PRICE));
            String brand = promptFunction.apply(PROMPT_PRODUCT_BRAND);

            System.out.println("Доступные категории:");
            productUseCase.getAvailableCategories()
                    .forEach(cat -> System.out.println(cat.getId() + ". " + cat.getName()));
            Long categoryId = Long.parseLong(promptFunction.apply(PROMPT_CATEGORY_ID_NEW));
            Integer stock = Integer.parseInt(promptFunction.apply(PROMPT_STOCK));

            Category category = productUseCase.getAvailableCategories().stream()
                    .filter(c -> c.getId().equals(categoryId))
                    .findFirst()
                    .orElse(null);

            if (category == null) {
                System.out.println(INVALID_CATEGORY_ID);
                return;
            }

            Product product = new Product(null, name, description, price, brand, category, stock);
            Product saved = productUseCase.addProduct(product);

            auditUseCase.logProductAction(
                    userUseCase.getCurrentUsername(),
                    "ДОБАВЛЕНИЕ_ТОВАРА",
                    "Добавлен товар: " + saved.getName()
            );

            System.out.println(PRODUCT_ADDED + saved);

        } catch (NumberFormatException e) {
            System.out.println(INVALID_NUMERIC_INPUT);
        } catch (IllegalArgumentException e) {
            System.out.println(ERROR_PREFIX + e.getMessage());
        }
    }
}