package com.marketplace.adapter.in.command;

import com.marketplace.application.port.in.ProductUseCase;
import com.marketplace.application.port.in.UserUseCase;
import com.marketplace.application.port.in.AuditUseCase;
import com.marketplace.domain.model.Product;

import java.math.BigDecimal;
import java.util.function.Function;

import static com.marketplace.constants.ConsoleMessagesConstants.*;

/**
 * Команда для редактирования существующего товара.
 */
public class EditProductCommand implements MenuCommand {

    private final ProductUseCase productUseCase;
    private final AuditUseCase auditUseCase;
    private final UserUseCase userUseCase;
    private final Function<String, String> promptFunction;

    /**
     * Конструктор команды редактирования товара с необходимыми зависимостями.
     *
     * @param productUseCase use case для выполнения логики обновления товара
     * @param auditUseCase   use case для логирования операций аудита
     * @param userUseCase    use case для получения информации о текущем пользователе
     * @param promptFunction функция для взаимодействия с пользователем
     */
    public EditProductCommand(ProductUseCase productUseCase,
                              AuditUseCase auditUseCase,
                              UserUseCase userUseCase,
                              Function<String, String> promptFunction) {
        this.productUseCase = productUseCase;
        this.auditUseCase = auditUseCase;
        this.userUseCase = userUseCase;
        this.promptFunction = promptFunction;
    }

    /**
     * Выполняет процесс редактирования товара - запрашивает ID товара и загружает его данные, позволяет ввести новые,
     * проверяет корректность и обновляет.
     */
    @Override
    public void execute() {
        System.out.println(EDIT_PRODUCT_HEADER);

        try {
            Long id = Long.parseLong(promptFunction.apply(PROMPT_PRODUCT_ID_EDIT));
            Product product = productUseCase.getProductById(id);
            System.out.println(CURRENT_PRODUCT + product);

            updateField("Новое название", product::setName, product.getName());
            updateField("Новое описание", product::setDescription, product.getDescription());

            String priceInput = promptFunction.apply("Новая цена (текущая: " + product.getPrice() + "): ");
            if (!priceInput.trim().isEmpty()) {
                BigDecimal price = new BigDecimal(priceInput);
                if (price.compareTo(BigDecimal.ZERO) >= 0) {
                    product.setPrice(price);
                } else {
                    System.out.println("Цена не может быть отрицательной.");
                }
            }

            updateField("Новый бренд", product::setBrand, product.getBrand());

            String stockInput = promptFunction.apply("Новое количество на складе (текущее: " +
                    product.getStockQuantity() + "): ");
            if (!stockInput.trim().isEmpty()) {
                int stock = Integer.parseInt(stockInput);
                if (stock >= 0) {
                    product.setStockQuantity(stock);
                } else {
                    System.out.println("Количество не может быть отрицательным.");
                }
            }

            if (productUseCase.updateProduct(product)) {
                Long userId = userUseCase.getCurrentUserId();
                String username = userUseCase.getCurrentUsername();
                if (userId != null && username != null) {
                    auditUseCase.logProductAction(
                            userId,
                            username,
                            "РЕДАКТИРОВАНИЕ_ТОВАРА",
                            "Отредактирован товар: " + product.getName(),
                            product.getId()
                    );
                }
                System.out.println(PRODUCT_UPDATED);
            } else {
                System.out.println(PRODUCT_UPDATE_FAILED);
            }
        } catch (NumberFormatException e) {
            System.out.println(INVALID_NUMERIC_INPUT);
        } catch (IllegalArgumentException e) {
            System.out.println(ERROR_PREFIX + e.getMessage());
        }
    }

    /**
     * Вспомогательный метод для обновления строкового поля товара.
     * Отображает пользователю текущее значение и предлагает ввести новое.
     * Если пользователь ввёл пустую строку, поле остаётся без изменений.
     *
     * @param label        описание поля для отображения
     * @param setter       метод установки значения
     * @param currentValue текущее значение поля
     */
    private void updateField(String label, java.util.function.Consumer<String> setter, String currentValue) {
        String input = promptFunction.apply(label + " (текущее: " + currentValue + "): ");
        if (!input.trim().isEmpty()) {
            setter.accept(input);
        }
    }
}