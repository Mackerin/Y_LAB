package com.marketplace;

import com.marketplace.adapter.in.ConsoleMenu;
import com.marketplace.adapter.out.FileDataPersistence;
import com.marketplace.adapter.out.InMemoryAuditRepository;
import com.marketplace.adapter.out.InMemoryProductRepository;
import com.marketplace.adapter.out.InMemoryUserRepository;
import com.marketplace.domain.model.User;
import com.marketplace.domain.service.AuditService;
import com.marketplace.domain.service.ProductService;
import com.marketplace.domain.service.UserService;

import static com.marketplace.constants.UserConstants.*;

/**
 * Основной класс приложения, инициализирующий и запускающий сервис каталога товаров.
 */
public class Main {

    private static FileDataPersistence dataPersistence;
    private static InMemoryProductRepository productRepository;
    private static InMemoryUserRepository userRepository;
    private static InMemoryAuditRepository auditRepository;

    /**
     * Точка входа в консольное приложение.
     * Выполняет инициализацию компонентов, загрузку данных и запуск интерфейса меню.
     *
     * @param args аргументы командной строки
     */
    public static void main(String[] args) {
        System.out.println("=== Запуск Сервиса каталога товаров ===");

        dataPersistence = new FileDataPersistence();

        initializeRepositories();

        loadData();

        ProductService productService = new ProductService(productRepository);
        UserService userService = new UserService(userRepository);
        AuditService auditService = new AuditService(auditRepository);

        addShutdownHook();

        ConsoleMenu consoleMenu = new ConsoleMenu(productService, userService, auditService);

        System.out.println("=== Система готова к работе ===\n");
        consoleMenu.start();
    }

    /**
     * Инициализирует все in-memory репозитории.
     * Создаёт новые экземпляры репозиториев для товаров, пользователей и записей аудита.
     */
    private static void initializeRepositories() {
        productRepository = new InMemoryProductRepository();
        userRepository = new InMemoryUserRepository();
        auditRepository = new InMemoryAuditRepository();
    }

    /**
     * Загружает данные из файлов в соответствующие репозитории.
     * Если пользователи отсутствуют, создаются пользователи по умолчанию.
     */
    private static void loadData() {
        System.out.println("\n--- Загрузка данных ---");

        productRepository.loadProducts(dataPersistence.loadProducts());

        var loadedUsers = dataPersistence.loadUsers();
        if (loadedUsers.isEmpty()) {
            initializeDefaultUsers();
        } else {
            userRepository.loadUsers(loadedUsers);
        }

        auditRepository.loadAuditLogs(dataPersistence.loadAuditLogs());

        System.out.println("--- Данные загружены ---\n");
    }

    /**
     * Создаёт пользователей по умолчанию (admin и user) и сохраняет их в репозиторий.
     * Вызывается при первом запуске приложения или отсутствии сохранённых пользователей.
     */
    private static void initializeDefaultUsers() {
        userRepository.save(new User(ADMIN_ID, ADMIN_USERNAME, ADMIN_PASSWORD, ADMIN_ROLE));
        userRepository.save(new User(USER_ID, USER_USERNAME, USER_PASSWORD, USER_ROLE));
        System.out.println("✓ Созданы пользователи по умолчанию");
    }

    /**
     * Сохраняет все данные в файлы.
     * Вызывается автоматически при завершении работы приложения.
     */
    private static void saveData() {
        System.out.println("\n--- Сохранение данных ---");

        dataPersistence.saveProducts(productRepository.getAllProductsForPersistence());
        dataPersistence.saveUsers(userRepository.getAllUsersForPersistence());
        dataPersistence.saveAuditLogs(auditRepository.getAllAuditLogsForPersistence());

        System.out.println("--- Данные сохранены ---");
    }

    /**
     * Регистрирует обработчик завершения работы JVM для гарантированного сохранения данных
     * даже при аварийном завершении приложения.
     */
    private static void addShutdownHook() {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\nЗавершение работы... Сохранение данных...");
            saveData();
            System.out.println("✓ Данные успешно сохранены. До свидания!");
        }));
    }
}