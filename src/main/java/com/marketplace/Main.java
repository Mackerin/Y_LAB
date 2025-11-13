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

    /**
     * Точка входа в консольное приложение.
     * Выполняет инициализацию компонентов, загрузку данных и запуск интерфейса меню.
     *
     * @param args аргументы командной строки
     */
    public static void main(String[] args) {
        System.out.println("=== Запуск Сервиса каталога товаров ===");

        FileDataPersistence dataPersistence = new FileDataPersistence();
        InMemoryProductRepository productRepository = new InMemoryProductRepository();
        InMemoryUserRepository userRepository = new InMemoryUserRepository();
        InMemoryAuditRepository auditRepository = new InMemoryAuditRepository();

        loadData(dataPersistence, productRepository, userRepository, auditRepository);

        ProductService productService = new ProductService(productRepository);
        UserService userService = new UserService(userRepository);
        AuditService auditService = new AuditService(auditRepository);

        addShutdownHook(dataPersistence, productRepository, userRepository, auditRepository);

        ConsoleMenu consoleMenu = new ConsoleMenu(productService, userService, auditService);

        System.out.println("=== Система готова к работе ===\n");
        consoleMenu.start();
    }

    /**
     * Загружает данные из файлов в соответствующие репозитории.
     * Если пользователи отсутствуют, создаются пользователи по умолчанию.
     */
    private static void loadData(
            FileDataPersistence dataPersistence,
            InMemoryProductRepository productRepository,
            InMemoryUserRepository userRepository,
            InMemoryAuditRepository auditRepository) {
        System.out.println("\n--- Загрузка данных ---");

        productRepository.loadProducts(dataPersistence.loadProducts());

        var loadedUsers = dataPersistence.loadUsers();
        if (loadedUsers.isEmpty()) {
            initializeDefaultUsers(userRepository);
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
    private static void initializeDefaultUsers(InMemoryUserRepository userRepository) {
        userRepository.save(new User(ADMIN_ID, ADMIN_USERNAME, ADMIN_PASSWORD, ADMIN_ROLE));
        userRepository.save(new User(USER_ID, USER_USERNAME, USER_PASSWORD, USER_ROLE));
        System.out.println("✓ Созданы пользователи по умолчанию");
    }

    /**
     * Регистрирует обработчик завершения работы JVM для гарантированного сохранения данных
     * даже при аварийном завершении приложения.
     */
    private static void addShutdownHook(
            FileDataPersistence dataPersistence,
            InMemoryProductRepository productRepository,
            InMemoryUserRepository userRepository,
            InMemoryAuditRepository auditRepository) {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("\nЗавершение работы... Сохранение данных...");
            saveData(dataPersistence, productRepository, userRepository, auditRepository);
            System.out.println("✓ Данные успешно сохранены. До свидания!");
        }));
    }

    /**
     * Сохраняет все данные в файлы.
     * Вызывается автоматически при завершении работы приложения.
     */
    private static void saveData(
            FileDataPersistence dataPersistence,
            InMemoryProductRepository productRepository,
            InMemoryUserRepository userRepository,
            InMemoryAuditRepository auditRepository) {
        System.out.println("\n--- Сохранение данных ---");
        dataPersistence.saveProducts(productRepository.getAllProductsForPersistence());
        dataPersistence.saveUsers(userRepository.getAllUsersForPersistence());
        dataPersistence.saveAuditLogs(auditRepository.getAllAuditLogsForPersistence());
        System.out.println("--- Данные сохранены ---");
    }
}