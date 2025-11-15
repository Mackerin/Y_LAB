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
     * Конструктор команды удаления товара с необходимыми зависимостями.
     *
     * @param productUseCase use case для выполнения логики удаления товара
     * @param auditUseCase   use case для логирования операций аудита
     * @param userUseCase    use case для получения информации о текущем пользователе
     * @param promptFunction функция для взаимодействия с пользователем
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
     * Выполняет процесс удаления товара - запрашивает ID товара у пользователя, получает и отображает информацию
     * о товаре и при подтверждении удаляет товар.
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
                    Long userId = userUseCase.getCurrentUserId();
                    String username = userUseCase.getCurrentUsername();

                    if (userId != null && username != null) {
                        auditUseCase.logProductAction(
                                userId,
                                username,
                                "УДАЛЕНИЕ_ТОВАРА",
                                "Удален товар с ID: " + id,
                                product.getId()
                        );
                    }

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