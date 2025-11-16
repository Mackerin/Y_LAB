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
 */
public class ConsoleMenu {

    private final Scanner scanner;
    private final ProductUseCase productUseCase;
    private final UserUseCase userUseCase;
    private final AuditUseCase auditUseCase;
    private volatile boolean running = true;

    private final Map<Integer, MenuCommand> adminCommands;
    private final Map<Integer, MenuCommand> userCommands;

    /**
     * Конструктор консольного меню.
     * Создаёт две мапы с командами - полный набор для администратора и ограниченный для пользователя.
     *
     * @param productUseCase use case для управления товарами
     * @param userUseCase    use case для управления сессией и ролями пользователей
     * @param auditUseCase   use case для логирования действий пользователей
     */
    public ConsoleMenu(ProductUseCase productUseCase, UserUseCase userUseCase, AuditUseCase auditUseCase) {
        this.scanner = new Scanner(System.in);
        this.productUseCase = productUseCase;
        this.userUseCase = userUseCase;
        this.auditUseCase = auditUseCase;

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
     * Запускает основной цикл приложения, который продолжается до тех пор, пока не будет вызвана команда выхода.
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
        scanner.close();
    }

    /**
     * Отображает приветственное сообщение при запуске приложения.
     */
    private void displayWelcomeMessage() {
        System.out.println(WELCOME_HEADER);
        System.out.println(WELCOME_MESSAGE);
    }

    /**
     * Отображает меню входа и обрабатывает ввод логина и пароля через команду {@link LoginCommand}.
     */
    private void displayLoginMenu() {
        System.out.println(LOGIN_MENU_HEADER);
        LoginCommand loginCommand = new LoginCommand(userUseCase, auditUseCase, this::promptForInput);
        loginCommand.execute();
    }

    /**
     * Отображает главное меню после успешного входа. Показывает информацию о текущем пользователе и
     * вызывает соответствующее подменю в зависимости от роли.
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
     * Отображает меню, доступное администратору.
     */
    private void displayAdminMenu() {
        for (String item : ADMIN_MENU) {
            System.out.println(item);
        }
    }

    /**
     * Отображает меню, доступное обычному пользователю.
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
     * Адресует выбранную команду нужному обработчику в зависимости от роли пользователя.
     *
     * @param choice номер выбранного пункта меню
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
     * Устанавливает флаг работы приложения в false. Используется командой {@link ExitCommand} для
     * остановки цикла меню.
     */
    private void setRunningFalse() {
        this.running = false;
    }

    /**
     * Запрашивает у пользователя ввод с консоли.
     *
     * @param prompt вводный текст
     * @return введённая пользователем строка
     */
    private String promptForInput(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    /**
     * Отображает список товаров.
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
     * Отображает результаты фильтрации товаров с заголовком.
     *
     * @param results    список отфильтрованных товаров
     * @param filterInfo описание применённого фильтра
     */
    private void displayFilterResults(List<Product> results, String filterInfo) {
        System.out.println("\n--- Результаты фильтрации (" + filterInfo + ") ---");
        displayProductList(results);
    }

    /**
     * Отображает журнал аудита.
     *
     * @param logs список записей журнала аудита
     */
    private void displayAuditLogs(List<AuditLog> logs) {
        if (logs.isEmpty()) {
            System.out.println(NO_AUDIT_LOGS);
        } else {
            logs.forEach(System.out::println);
        }
    }

    /**
     * Отображает сообщение об ошибке при некорректном выборе пункта меню.
     */
    private void displayInvalidChoice() {
        System.out.println(INVALID_CHOICE);
    }
}