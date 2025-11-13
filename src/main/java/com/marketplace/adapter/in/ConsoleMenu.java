package com.marketplace.adapter.in;

import com.marketplace.adapter.in.command.*;
import com.marketplace.application.port.in.ProductUseCase;
import com.marketplace.application.port.in.UserUseCase;
import com.marketplace.application.port.in.AuditUseCase;
import com.marketplace.domain.model.Product;
import com.marketplace.domain.model.AuditLog;

import java.util.List;
import java.util.Map;
import java.util.Scanner;

import static com.marketplace.constants.ConsoleMessagesConstants.*;

/**
 * Консольный адаптер для взаимодействия с пользователем.
 * Обрабатывает ввод/вывод через консольный интерфейс, используя паттерн Command для обработки пунктов меню.
 */
public class ConsoleMenu {

    private final Scanner scanner;
    private final ProductUseCase productUseCase;
    private final UserUseCase userUseCase;
    private final AuditUseCase auditUseCase;
    private boolean running;

    private final Map<Integer, MenuCommand> adminCommands;
    private final Map<Integer, MenuCommand> userCommands;

    /**
     * Создаёт консольный адаптер с необходимыми use case-интерфейсами и инициализирует
     * наборы команд для разных ролей пользователей.
     *
     * @param productUseCase use case для работы с товарами
     * @param userUseCase    use case для управления пользователями и сессиями
     * @param auditUseCase   use case для ведения журнала аудита
     */
    public ConsoleMenu(ProductUseCase productUseCase, UserUseCase userUseCase, AuditUseCase auditUseCase) {
        this.scanner = new Scanner(System.in);
        this.productUseCase = productUseCase;
        this.userUseCase = userUseCase;
        this.auditUseCase = auditUseCase;
        this.running = true;
        this.adminCommands = Map.ofEntries(
                Map.entry(1, new ViewAllProductsCommand(productUseCase, this::displayProductList)),
                Map.entry(2, new SearchProductsCommand(productUseCase, this::displayProductList,
                        this::promptForInput)),
                Map.entry(3, new FilterProductsCommand(productUseCase, this::displayFilterResults,
                        this::promptForInput)),
                Map.entry(4, new AddProductCommand(productUseCase, auditUseCase, userUseCase,
                        this::promptForInput)),
                Map.entry(5, new EditProductCommand(productUseCase, auditUseCase, userUseCase,
                        this::promptForInput)),
                Map.entry(6, new DeleteProductCommand(productUseCase, auditUseCase, userUseCase,
                        this::promptForInput)),
                Map.entry(7, new ViewAuditLogsCommand(auditUseCase, this::displayAuditLogs)),
                Map.entry(8, new ViewMetricsCommand(productUseCase, userUseCase)),
                Map.entry(9, new LogoutCommand(userUseCase, auditUseCase)),
                Map.entry(0, new ExitCommand(this::setRunningFalse))
        );
        this.userCommands = Map.of(
                1, adminCommands.get(1),
                2, adminCommands.get(2),
                3, adminCommands.get(3),
                4, adminCommands.get(9),
                0, adminCommands.get(0)
        );
    }

    /**
     * Запускает основной цикл консольного меню.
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
     * Обрабатывает результат попытки входа, и записывает событие в журнал аудита.
     *
     * @param success  результат авторизации (true — успешна, false — неуспешна)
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
     * Отображает главное меню в зависимости от роли пользователя.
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
     * Выполняет выбранную команду в зависимости от роли пользователя.
     *
     * @param choice номер пункта меню
     */
    private void processMainMenuChoice(int choice) {
        MenuCommand command = userUseCase.isAdmin()
                ? adminCommands.get(choice)
                : userCommands.get(choice);

        if (command != null) {
            command.execute();
        } else {
            displayInvalidChoice();
        }
    }

    /**
     * Устанавливает флаг завершения работы в false.
     * Используется командой ExitCommand.
     */
    private void setRunningFalse() {
        this.running = false;
    }

    /**
     * Запрашивает ввод от пользователя.
     *
     * @param prompt текст подсказки
     * @return введённая строка без пробелов по краям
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
     * Отображает результаты фильтрации с указанием критерия.
     *
     * @param results    отфильтрованные товары
     * @param filterInfo описание критерия фильтрации
     */
    private void displayFilterResults(List<Product> results, String filterInfo) {
        System.out.println("\n--- Результаты фильтрации (" + filterInfo + ") ---");
        displayProductList(results);
    }

    /**
     * Отображает записи журнала аудита или сообщение об их отсутствии.
     *
     * @param logs список записей аудита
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