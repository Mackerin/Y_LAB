package com.marketplace.adapter.in.command;

import com.marketplace.application.port.in.ProductUseCase;
import com.marketplace.application.port.in.UserUseCase;
import com.marketplace.application.port.in.AuditUseCase;
import com.marketplace.domain.model.Product;
import com.marketplace.domain.model.Category;

import java.math.BigDecimal;
import java.util.List;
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
     * Конструктор команды с необходимыми зависимостями.
     *
     * @param productUseCase use case для управления товарами
     * @param auditUseCase   use case для логирования аудита
     * @param userUseCase    use case для получения данных текущего пользователя
     * @param promptFunction функция для взаимодействия с пользователем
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
     * Выполняет процесс добавления товара - запрашивает данные у пользователя, проверяет корректность категории,
     * создаёт и сохраняет товар.
     */
    @Override
    public void execute() {
        System.out.println(ADD_PRODUCT_HEADER);

        try {
            String name = promptFunction.apply(PROMPT_PRODUCT_NAME);
            String description = promptFunction.apply(PROMPT_DESCRIPTION);
            BigDecimal price = new BigDecimal(promptFunction.apply(PROMPT_PRICE));
            String brand = promptFunction.apply(PROMPT_PRODUCT_BRAND);

            List<Category> categories = productUseCase.getAvailableCategories();
            displayCategories(categories);
            Long categoryId = Long.parseLong(promptFunction.apply(PROMPT_CATEGORY_ID_NEW));
            Integer stock = Integer.parseInt(promptFunction.apply(PROMPT_STOCK));

            Category category = findCategoryById(categories, categoryId);
            if (category == null) {
                System.out.println(INVALID_CATEGORY_ID);
                return;
            }

            Product product = new Product(null, name, description, price, brand, category, stock);
            saveProductAndLogAudit(product);

        } catch (NumberFormatException e) {
            System.out.println(INVALID_NUMERIC_INPUT);
        } catch (IllegalArgumentException e) {
            System.out.println(ERROR_PREFIX + e.getMessage());
        }
    }

    /**
     * Отображает список доступных категорий в консоль.
     */
    private void displayCategories(List<Category> categories) {
        System.out.println("Доступные категории:");
        categories.forEach(cat -> System.out.println(cat.getId() + ". " + cat.getName()));
    }

    /**
     * Находит категорию по её идентификатору в списке доступных.
     *
     * @param categories список доступных категорий
     * @param categoryId идентификатор искомой категории
     * @return категория или null, если не найдена
     */
    private Category findCategoryById(List<Category> categories, Long categoryId) {
        return categories.stream()
                .filter(c -> c.getId().equals(categoryId))
                .findFirst()
                .orElse(null);
    }

    /**
     * Сохраняет товар, и записывает событие в аудит от имени текущего пользователя.
     *
     * @param product товар для сохранения
     */
    private void saveProductAndLogAudit(Product product) {
        Product saved = productUseCase.addProduct(product);

        Long userId = userUseCase.getCurrentUserId();
        String username = userUseCase.getCurrentUsername();

        if (userId != null && username != null) {
            auditUseCase.logProductAction(
                    userId,
                    username,
                    "ДОБАВЛЕНИЕ_ТОВАРА",
                    "Добавлен товар: " + saved.getName(),
                    saved.getId()
            );
        }

        System.out.println(PRODUCT_ADDED + saved);
    }
}