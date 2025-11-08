package com.marketplace.adapter.in;

import com.marketplace.application.port.in.ProductUseCase;
import com.marketplace.application.port.in.UserUseCase;
import com.marketplace.application.port.in.AuditUseCase;
import com.marketplace.constants.ConsoleMessagesConstants;
import com.marketplace.domain.model.AuditLog;
import com.marketplace.domain.model.Product;
import com.marketplace.domain.model.Category;

import java.util.List;
import java.util.Map;
import java.util.Scanner;

import static com.marketplace.constants.ConsoleMessagesConstants.*;
import static com.marketplace.constants.MetricsConstants.*;

/**
 * Консольный адаптер для взаимодействия с пользователем.
 * Обрабатывает ввод/вывод через консольный интерфейс.
 */
public class ConsoleMenu {
    private final Scanner scanner;
    private final ProductUseCase productUseCase;
    private final UserUseCase userUseCase;
    private final AuditUseCase auditUseCase;
    private boolean running;

    /**
     * Конструктор ConsoleMenu с необходимыми use cases.
     *
     * @param productUseCase реализация use case для товаров
     * @param userUseCase    реализация use case для пользователей
     * @param auditUseCase   реализация use case для аудита
     */
    public ConsoleMenu(ProductUseCase productUseCase, UserUseCase userUseCase, AuditUseCase auditUseCase) {
        this.scanner = new Scanner(System.in);
        this.productUseCase = productUseCase;
        this.userUseCase = userUseCase;
        this.auditUseCase = auditUseCase;
        this.running = true;
    }

    /**
     * Запускает цикл взаимодействия с консольным меню.
     */
    public void start() {
        displayWelcomeMessage();

        while (running) {
            if (!userUseCase.isLoggedIn()) {
                displayLoginMenu();
            } else {
                displayMainMenu();
            }
        }

        cleanupResources();
    }

    /**
     * Отображает приветственное сообщение при запуске приложения.
     */
    private void displayWelcomeMessage() {
        System.out.println(WELCOME_HEADER);
        System.out.println(WELCOME_MESSAGE);
    }

    /**
     * Отображает меню входа в систему и обрабатывает попытку авторизации.
     */
    private void displayLoginMenu() {
        System.out.println(LOGIN_MENU_HEADER);
        String username = promptForInput(PROMPT_USERNAME);
        String password = promptForInput(PROMPT_PASSWORD);

        boolean loginSuccess = userUseCase.login(username, password);
        handleLoginResult(loginSuccess, username);
    }

    /**
     * Обрабатывает результат попытки входа в систему, и записывает событие в журнал аудита.
     *
     * @param success  результат авторизации (true - успешна, false - неуспешна)
     * @param username имя пользователя
     */
    private void handleLoginResult(boolean success, String username) {
        if (success) {
            auditUseCase.logLogin(username);
            System.out.println(LOGIN_SUCCESS + username);
        } else {
            System.out.println(LOGIN_FAILURE);
        }
    }

    /**
     * Отображает главное меню для авторизованного пользователя с различными опциями в зависимости от роли.
     */
    private void displayMainMenu() {
        System.out.println(MAIN_MENU_HEADER);
        System.out.println(CURRENT_USER + userUseCase.getCurrentUsername());

        if (userUseCase.isAdmin()) {
            displayAdminMenu();
        } else {
            displayUserMenu();
        }

        handleMainMenuChoice();
    }

    /**
     * Отображает меню опций для администратора.
     */
    private void displayAdminMenu() {
        for (String item : ADMIN_MENU) {
            System.out.println(item);
        }
    }

    /**
     * Отображает меню опций для обычного пользователя.
     */
    private void displayUserMenu() {
        for (String item : USER_MENU) {
            System.out.println(item);
        }
    }

    /**
     * Обрабатывает выбор пользователя в главном меню.
     */
    private void handleMainMenuChoice() {
        try {
            int choice = Integer.parseInt(promptForInput(PROMPT_MENU_CHOICE));
            processMainMenuChoice(choice);
        } catch (NumberFormatException e) {
            System.out.println(INVALID_INPUT);
        }
    }

    /**
     * Производит маршрутизацию выбора меню в зависимости от роли пользователя.
     *
     * @param choice номер выбранного пункта меню
     */
    private void processMainMenuChoice(int choice) {
        if (userUseCase.isAdmin()) {
            processAdminMenuChoice(choice);
        } else {
            processUserMenuChoice(choice);
        }
    }

    /**
     * Обрабатывает выбор пункта меню администратора.
     *
     * @param choice номер выбранного пункта меню
     */
    private void processAdminMenuChoice(int choice) {
        switch (choice) {
            case 1 -> viewAllProducts();
            case 2 -> searchProducts();
            case 3 -> filterProducts();
            case 4 -> addProduct();
            case 5 -> editProduct();
            case 6 -> deleteProduct();
            case 7 -> viewAuditLogs();
            case 8 -> viewMetrics();
            case 9 -> logout();
            case 0 -> exit();
            default -> displayInvalidChoice();
        }
    }

    /**
     * Обрабатывает выбор пункта меню обычного пользователя.
     *
     * @param choice номер выбранного пункта меню
     */
    private void processUserMenuChoice(int choice) {
        switch (choice) {
            case 1 -> viewAllProducts();
            case 2 -> searchProducts();
            case 3 -> filterProducts();
            case 4 -> logout();
            case 0 -> exit();
            default -> displayInvalidChoice();
        }
    }

    /**
     * Отображает список всех товаров в каталоге.
     */
    private void viewAllProducts() {
        System.out.println(ALL_PRODUCTS_HEADER);
        List<Product> products = productUseCase.getAllProducts();
        displayProductList(products);
    }

    /**
     * Выполняет поиск товаров по ключевому слову и отображает результаты.
     */
    private void searchProducts() {
        System.out.println(SEARCH_HEADER);
        String keyword = promptForInput(PROMPT_SEARCH_KEYWORD);

        if (keyword == null || keyword.trim().isEmpty()) {
            System.out.println(INVALID_KEYWORD);
            return;
        }

        List<Product> results = productUseCase.searchProducts(keyword);
        displayProductList(results);
    }

    /**
     * Отображает меню фильтрации и обрабатывает выбор типа фильтрации.
     */
    private void filterProducts() {
        System.out.println(FILTER_HEADER);
        System.out.println(FILTER_BY_CATEGORY);
        System.out.println(FILTER_BY_BRAND);
        System.out.println(FILTER_BY_PRICE);

        try {
            int filterChoice = Integer.parseInt(promptForInput(PROMPT_FILTER_TYPE));
            handleFilterChoice(filterChoice);
        } catch (NumberFormatException e) {
            System.out.println(ConsoleMessagesConstants.INVALID_INPUT);
        }
    }

    /**
     * Обрабатывает выбор типа фильтрации (категория, бренд, цена).
     *
     * @param choice номер выбранного типа фильтрации
     */
    private void handleFilterChoice(int choice) {
        switch (choice) {
            case 1 -> filterByCategory();
            case 2 -> filterByBrand();
            case 3 -> filterByPriceRange();
            default -> System.out.println(INVALID_FILTER_CHOICE);
        }
    }

    /**
     * Выполняет фильтрацию товаров по категории и отображает результаты.
     */
    private void filterByCategory() {
        System.out.println(CATEGORIES_HEADER);
        productUseCase.getAvailableCategories()
                .forEach(cat -> System.out.println(cat.getId() + ". " + cat.getName()));

        try {
            Long categoryId = Long.parseLong(promptForInput(PROMPT_CATEGORY_ID));

            Category selectedCategory = productUseCase.getAvailableCategories().stream()
                    .filter(cat -> cat.getId().equals(categoryId))
                    .findFirst()
                    .orElse(null);

            if (selectedCategory != null) {
                List<Product> results = productUseCase.findByCategory(selectedCategory);
                displayFilterResults(results, "Категория: " + selectedCategory.getName());
            } else {
                System.out.println(INVALID_CATEGORY_ID);
            }
        } catch (NumberFormatException e) {
            System.out.println(INVALID_INPUT);
        }
    }

    /**
     * Выполняет фильтрацию товаров по бренду и отображает результаты.
     */
    private void filterByBrand() {
        String brand = promptForInput(PROMPT_BRAND);

        if (brand == null || brand.trim().isEmpty()) {
            System.out.println(INVALID_BRAND);
            return;
        }

        List<Product> results = productUseCase.findByBrand(brand);
        displayFilterResults(results, "Бренд: " + brand);
    }

    /**
     * Выполняет фильтрацию товаров по диапазону цен и отображает результаты.
     */
    private void filterByPriceRange() {
        try {
            Double minPrice = Double.parseDouble(promptForInput(PROMPT_MIN_PRICE));
            Double maxPrice = Double.parseDouble(promptForInput(PROMPT_MAX_PRICE));

            if (minPrice < 0 || maxPrice < 0 || minPrice > maxPrice) {
                System.out.println(INVALID_PRICE_RANGE);
                return;
            }

            List<Product> results = productUseCase.findByPriceRange(minPrice, maxPrice);
            displayFilterResults(results, String.format("Цена: %.2f - %.2f", minPrice, maxPrice));
        } catch (NumberFormatException e) {
            System.out.println("Неверный ввод цены.");
        }
    }

    /**
     * Добавляет новый товар в каталог через интерактивный ввод данных.
     */
    private void addProduct() {
        System.out.println(ADD_PRODUCT_HEADER);

        try {
            String name = promptForInput(PROMPT_PRODUCT_NAME);
            String description = promptForInput(PROMPT_DESCRIPTION);
            Double price = Double.parseDouble(promptForInput(PROMPT_PRICE));
            String brand = promptForInput(PROMPT_PRODUCT_BRAND);

            System.out.println("Доступные категории:");
            productUseCase.getAvailableCategories()
                    .forEach(cat -> System.out.println(cat.getId() + ". " + cat.getName()));
            Long categoryId = Long.parseLong(promptForInput(PROMPT_CATEGORY_ID_NEW));
            Integer stock = Integer.parseInt(promptForInput(PROMPT_STOCK));

            Category selectedCategory = productUseCase.getAvailableCategories().stream()
                    .filter(cat -> cat.getId().equals(categoryId))
                    .findFirst()
                    .orElse(null);

            if (selectedCategory == null) {
                System.out.println(INVALID_CATEGORY_ID);
                return;
            }

            Product product = new Product(null, name, description, price, brand, selectedCategory, stock);
            Product savedProduct = productUseCase.addProduct(product);

            auditUseCase.logProductAction(
                    userUseCase.getCurrentUsername(),
                    "ДОБАВЛЕНИЕ_ТОВАРА",
                    "Добавлен товар: " + savedProduct.getName()
            );

            System.out.println(PRODUCT_ADDED + savedProduct);

        } catch (NumberFormatException e) {
            System.out.println(INVALID_NUMERIC_INPUT);
        } catch (IllegalArgumentException e) {
            System.out.println(ERROR_PREFIX + e.getMessage());
        }
    }

    /**
     * Редактирует существующий товар в каталоге через интерактивный ввод данных.
     */
    private void editProduct() {
        System.out.println(EDIT_PRODUCT_HEADER);

        try {
            Long productId = Long.parseLong(promptForInput(PROMPT_PRODUCT_ID_EDIT));
            Product existingProduct = productUseCase.getProductById(productId);

            System.out.println(CURRENT_PRODUCT + existingProduct);

            String name = promptForInput("Новое название (текущее: " + existingProduct.getName() + "): ");
            if (!name.trim().isEmpty()) {
                existingProduct.setName(name);
            }

            String description = promptForInput("Новое описание (текущее: " + existingProduct.getDescription() + "): ");
            if (!description.trim().isEmpty()) {
                existingProduct.setDescription(description);
            }

            String priceInput = promptForInput("Новая цена (текущая: " + existingProduct.getPrice() + "): ");
            if (!priceInput.trim().isEmpty()) {
                Double price = Double.parseDouble(priceInput);
                if (price >= 0) {
                    existingProduct.setPrice(price);
                } else {
                    System.out.println("Цена не может быть отрицательной.");
                }
            }

            String brand = promptForInput("Новый бренд (текущий: " + existingProduct.getBrand() + "): ");
            if (!brand.trim().isEmpty()) {
                existingProduct.setBrand(brand);
            }

            String stockInput = promptForInput("Новое количество на складе (текущее: " +
                    existingProduct.getStockQuantity() + "): ");
            if (!stockInput.trim().isEmpty()) {
                Integer stock = Integer.parseInt(stockInput);
                if (stock >= 0) {
                    existingProduct.setStockQuantity(stock);
                } else {
                    System.out.println("Количество не может быть отрицательным.");
                }
            }

            if (productUseCase.updateProduct(existingProduct)) {
                auditUseCase.logProductAction(
                        userUseCase.getCurrentUsername(),
                        "РЕДАКТИРОВАНИЕ_ТОВАРА",
                        "Отредактирован товар: " + existingProduct.getName()
                );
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
     * Удаляет товар из каталога с подтверждением действия.
     */
    private void deleteProduct() {
        System.out.println(DELETE_PRODUCT_HEADER);

        try {
            Long productId = Long.parseLong(promptForInput(PROMPT_PRODUCT_ID_DELETE));
            Product product = productUseCase.getProductById(productId);

            System.out.println(PRODUCT_TO_DELETE + product);
            String confirmation = promptForInput(CONFIRM_DELETE);

            if ("y".equalsIgnoreCase(confirmation)) {
                if (productUseCase.deleteProduct(productId)) {
                    auditUseCase.logProductAction(
                            userUseCase.getCurrentUsername(),
                            "УДАЛЕНИЕ_ТОВАРА",
                            "Удален товар с ID: " + productId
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

    /**
     * Отображает полный журнал записей аудита системы.
     */
    private void viewAuditLogs() {
        System.out.println(AUDIT_LOGS_HEADER);
        List<AuditLog> logs = auditUseCase.getAuditLogs();
        displayAuditLogs(logs);
    }

    /**
     * Отображает системные метрики производительности и статистику использования.
     */
    private void viewMetrics() {
        System.out.println(METRICS_HEADER);

        System.out.println(BASIC_METRICS_HEADER);
        System.out.println(TOTAL_PRODUCTS_MESSAGE + productUseCase.getTotalProducts());
        System.out.println(TOTAL_USERS + userUseCase.getTotalUsers());
        System.out.println(ACTIVE_USERS + userUseCase.getActiveUsersCount());

        Map<String, Object> metrics = productUseCase.getSystemMetrics();

        System.out.println(PERFORMANCE_HEADER);
        System.out.println(TOTAL_REQUESTS_MESSAGE + metrics.get(TOTAL_REQUESTS));
        System.out.println(SYSTEM_UPTIME_MESSAGE + metrics.get(SYSTEM_UPTIME));

        System.out.println(CACHE_HEADER);
        System.out.println(PRODUCT_CACHE_SIZE_MESSAGE + metrics.get(PRODUCT_CACHE_SIZE));
        System.out.println(SEARCH_CACHE_SIZE_MESSAGE + metrics.get(SEARCH_CACHE_SIZE));
        System.out.printf(CACHE_HIT_RATE_MESSAGE, metrics.get(CACHE_HIT_RATE));

        @SuppressWarnings("unchecked")
        Map<String, Object> performance = (Map<String, Object>) metrics.get(PERFORMANCE);
        if (performance != null && !performance.isEmpty()) {
            System.out.println(REQUEST_TIME_HEADER);

            String[] requestTypes = {SEARCH, GET_BY_ID, GET_ALL, FILTER, ADD, UPDATE, DELETE};
            Map<String, String> typeNames = Map.of(
                    SEARCH, "Поиск",
                    GET_BY_ID, "Получение по ID",
                    GET_ALL, "Получение всех",
                    FILTER, "Фильтрация",
                    ADD, "Добавление",
                    UPDATE, "Обновление",
                    DELETE, "Удаление"
            );

            for (String type : requestTypes) {
                Object avgTimeObj = performance.get(type + "_avg");
                Object maxTimeObj = performance.get(type + "_max");
                Object countObj = performance.get(type + "_count");

                if (avgTimeObj != null && countObj != null) {
                    double avgTime = avgTimeObj instanceof Double ? (Double) avgTimeObj :
                            avgTimeObj instanceof Integer ? ((Integer) avgTimeObj).doubleValue() : 0.0;

                    long maxTime = maxTimeObj instanceof Long ? (Long) maxTimeObj :
                            maxTimeObj instanceof Integer ? ((Integer) maxTimeObj).longValue() : 0L;

                    long count = countObj instanceof Long ? (Long) countObj :
                            countObj instanceof Integer ? ((Integer) countObj).longValue() : 0L;

                    if (count > 0) {
                        String typeName = typeNames.getOrDefault(type, type);
                        System.out.printf("• %s: среднее=%.2f, макс=%d, всего=%d\n",
                                typeName, avgTime, maxTime, count);
                    }
                }
            }
        }

        @SuppressWarnings("unchecked")
        Map<String, Long> requestCounts = (Map<String, Long>) metrics.get(REQUEST_COUNTS);
        if (requestCounts != null && !requestCounts.isEmpty()) {
            System.out.println(REQUEST_COUNTS_HEADER);
            requestCounts.entrySet().stream()
                    .filter(entry -> entry.getValue() > 0)
                    .forEach(entry -> {
                        String typeName = Map.of(
                                SEARCH, "Поисков",
                                GET_BY_ID, "Получений по ID",
                                GET_ALL, "Получений всех",
                                FILTER, "Фильтраций",
                                ADD, "Добавлений",
                                UPDATE, "Обновлений",
                                DELETE, "Удалений"
                        ).getOrDefault(entry.getKey(), entry.getKey());
                        System.out.println("• " + typeName + ": " + entry.getValue());
                    });
        }
    }

    /**
     * Выполняет выход текущего пользователя из системы, и записывает событие в журнал аудита.
     */
    private void logout() {
        String username = userUseCase.getCurrentUsername();
        userUseCase.logout();
        auditUseCase.logLogout(username);
        System.out.println(LOGOUT_SUCCESS);
    }

    /**
     * Завершает работу приложения.
     */
    private void exit() {
        System.out.println(EXIT_MESSAGE);
        running = false;
        System.out.println(GOODBYE);
    }

    /**
     * Запрашивает ввод от пользователя.
     *
     * @param prompt системный текст
     * @return введенная пользователем строка (без начальных и конечных пробелов)
     */
    private String promptForInput(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    /**
     * Отображает список товаров или сообщение об отсутствии результатов.
     *
     * @param products список товаров для отображения
     */
    private void displayProductList(List<Product> products) {
        if (products.isEmpty()) {
            System.out.println(NO_PRODUCTS_FOUND);
        } else {
            products.forEach(System.out::println);
        }
    }

    /**
     * Отображает результаты фильтрации с указанием критериев фильтрации.
     *
     * @param results    список отфильтрованных товаров
     * @param filterInfo описание применённых критериев фильтрации
     */
    private void displayFilterResults(List<Product> results, String filterInfo) {
        System.out.println("\n--- Результаты фильтрации (" + filterInfo + ") ---");
        displayProductList(results);
    }

    /**
     * Отображает записи журнала аудита или сообщение об их отсутствии.
     *
     * @param logs список записей аудита для отображения
     */
    private void displayAuditLogs(List<AuditLog> logs) {
        if (logs.isEmpty()) {
            System.out.println(NO_AUDIT_LOGS);
        } else {
            logs.forEach(System.out::println);
        }
    }

    /**
     * Отображает сообщение о недопустимом выборе в меню.
     */
    private void displayInvalidChoice() {
        System.out.println(INVALID_CHOICE);
    }

    /**
     * Освобождает ресурсы при завершении работы.
     */
    private void cleanupResources() {
        scanner.close();
    }
}