package com.marketplace.adapter.in.command;

import com.marketplace.application.port.in.ProductUseCase;
import com.marketplace.application.port.in.UserUseCase;
import com.marketplace.application.port.in.AuditUseCase;
import com.marketplace.domain.model.Product;

import java.util.function.Function;

import static com.marketplace.constants.ConsoleMessagesConstants.*;

/**
 * Команда для удаления товара из каталога.
 */
public class DeleteProductCommand implements MenuCommand {

    private final ProductUseCase productUseCase;
    private final AuditUseCase auditUseCase;
    private final UserUseCase userUseCase;
    private final Function<String, String> promptFunction;

    /**
     * Конструктор команды.
     *
     * @param productUseCase use case для работы с товарами
     * @param auditUseCase   use case для аудита
     * @param userUseCase    use case для получения текущего пользователя
     * @param promptFunction функция запроса ввода
     */
    public DeleteProductCommand(ProductUseCase productUseCase,
                                AuditUseCase auditUseCase,
                                UserUseCase userUseCase,
                                Function<String, String> promptFunction) {
        this.productUseCase = productUseCase;
        this.auditUseCase = auditUseCase;
        this.userUseCase = userUseCase;
        this.promptFunction = promptFunction;
    }

    /**
     * Выполняет удаление товара:
     * запрашивает ID товара, показывает его данные,
     * требует подтверждение действия и удаляет товар.
     * Успешное удаление фиксируется в журнале аудита.
     */
    @Override
    public void execute() {
        System.out.println(DELETE_PRODUCT_HEADER);

        try {
            Long id = Long.parseLong(promptFunction.apply(PROMPT_PRODUCT_ID_DELETE));
            Product product = productUseCase.getProductById(id);
            System.out.println(PRODUCT_TO_DELETE + product);

            String confirm = promptFunction.apply(CONFIRM_DELETE);
            if ("y".equalsIgnoreCase(confirm)) {
                if (productUseCase.deleteProduct(id)) {
                    auditUseCase.logProductAction(
                            userUseCase.getCurrentUsername(),
                            "УДАЛЕНИЕ_ТОВАРА",
                            "Удален товар с ID: " + id
                    );
                    System.out.println(PRODUCT_DELETED);
                } else {
                    System.out.println(PRODUCT_DELETE_FAILED);
                }
            }
        } catch (NumberFormatException e) {
            System.out.println(INVALID_PRODUCT_ID);
        } catch (IllegalArgumentException e) {
            System.out.println(ERROR_PREFIX + e.getMessage());
        }
    }
}