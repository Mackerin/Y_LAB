package com.marketplace.constants;

/**
 * Содержит все сообщения для пользовательского интерфейса консоли.
 */
public final class ConsoleMessagesConstants {
    // Приветствие
    public static final String WELCOME_HEADER = "=== Сервис каталога товаров ===";
    public static final String WELCOME_MESSAGE = "Добро пожаловать в систему каталога маркетплейса!";

    // Вход в систему
    public static final String LOGIN_MENU_HEADER = "\n--- Вход в систему ---";
    public static final String PROMPT_USERNAME = "Имя пользователя: ";
    public static final String PROMPT_PASSWORD = "Пароль: ";
    public static final String LOGIN_SUCCESS = "Вход выполнен успешно! Добро пожаловать, ";
    public static final String LOGIN_FAILURE = "Неверные учетные данные. Попробуйте снова.";

    // Главное меню
    public static final String MAIN_MENU_HEADER = "\n=== Главное меню ===";
    public static final String CURRENT_USER = "Вы вошли как: ";
    public static final String PROMPT_MENU_CHOICE = "Выберите опцию: ";
    public static final String INVALID_CHOICE = "Неверный выбор. Пожалуйста, попробуйте снова.";

    // Товары
    public static final String ALL_PRODUCTS_HEADER = "\n--- Все товары ---";
    public static final String SEARCH_HEADER = "\n--- Поиск товаров ---";
    public static final String PROMPT_SEARCH_KEYWORD = "Введите ключевое слово для поиска: ";
    public static final String INVALID_KEYWORD = "Неверное ключевое слово для поиска.";
    public static final String NO_PRODUCTS_FOUND = "Товары не найдены.";

    // Фильтрация
    public static final String FILTER_HEADER = "\n--- Фильтрация товаров ---";
    public static final String FILTER_BY_CATEGORY = "1. По категории";
    public static final String FILTER_BY_BRAND = "2. По бренду";
    public static final String FILTER_BY_PRICE = "3. По диапазону цен";
    public static final String PROMPT_FILTER_TYPE = "Выберите тип фильтра: ";
    public static final String INVALID_FILTER_CHOICE = "Неверный выбор.";
    public static final String CATEGORIES_HEADER = "\nДоступные категории:";
    public static final String PROMPT_CATEGORY_ID = "Введите ID категории: ";
    public static final String INVALID_CATEGORY_ID = "Неверный ID категории.";
    public static final String PROMPT_BRAND = "Введите название бренда: ";
    public static final String INVALID_BRAND = "Неверное название бренда.";
    public static final String PROMPT_MIN_PRICE = "Введите минимальную цену: ";
    public static final String PROMPT_MAX_PRICE = "Введите максимальную цену: ";
    public static final String INVALID_PRICE_RANGE = "Неверный диапазон цен.";

    // Добавление/редактирование/удаление
    public static final String ADD_PRODUCT_HEADER = "\n--- Добавление нового товара ---";
    public static final String PROMPT_PRODUCT_NAME = "Название товара: ";
    public static final String PROMPT_DESCRIPTION = "Описание: ";
    public static final String PROMPT_PRICE = "Цена: ";
    public static final String PROMPT_PRODUCT_BRAND = "Бренд: ";
    public static final String PROMPT_CATEGORY_ID_NEW = "ID категории: ";
    public static final String PROMPT_STOCK = "Количество на складе: ";
    public static final String INVALID_NUMERIC_INPUT = "Неверный числовой ввод.";
    public static final String PRODUCT_ADDED = "Товар успешно добавлен: ";
    public static final String EDIT_PRODUCT_HEADER = "\n--- Редактирование товара ---";
    public static final String CURRENT_PRODUCT = "Текущий товар: ";
    public static final String PRODUCT_UPDATED = "Товар успешно обновлен.";
    public static final String PRODUCT_UPDATE_FAILED = "Не удалось обновить товар.";
    public static final String DELETE_PRODUCT_HEADER = "\n--- Удаление товара ---";
    public static final String PROMPT_PRODUCT_ID_DELETE = "Введите ID товара для удаления: ";
    public static final String PROMPT_PRODUCT_ID_EDIT = "Введите ID товара для редактирования: ";
    public static final String PRODUCT_TO_DELETE = "Товар для удаления: ";
    public static final String CONFIRM_DELETE = "Вы уверены? (y/n): ";
    public static final String INVALID_PRODUCT_ID = "Неверный ID товара.";
    public static final String PRODUCT_DELETED = "Товар успешно удален.";
    public static final String PRODUCT_DELETE_FAILED = "Не удалось удалить товар.";

    // Аудит и метрики
    public static final String AUDIT_LOGS_HEADER = "\n--- Логи аудита ---";
    public static final String NO_AUDIT_LOGS = "Логи аудита не найдены.";
    public static final String METRICS_HEADER = "\n--- Метрики системы ---";
    public static final String BASIC_METRICS_HEADER = "ОСНОВНЫЕ МЕТРИКИ:";
    public static final String TOTAL_PRODUCTS_MESSAGE = "• Всего товаров: ";
    public static final String TOTAL_USERS = "• Всего пользователей: ";
    public static final String ACTIVE_USERS = "• Активных пользователей: ";
    public static final String PERFORMANCE_HEADER = "\nПРОИЗВОДИТЕЛЬНОСТЬ:";
    public static final String TOTAL_REQUESTS_MESSAGE = "• Всего запросов: ";
    public static final String SYSTEM_UPTIME_MESSAGE = "• Время работы системы: ";
    public static final String CACHE_HEADER = "\nКЭШ:";
    public static final String PRODUCT_CACHE_SIZE_MESSAGE = "• Размер кэша товаров: ";
    public static final String SEARCH_CACHE_SIZE_MESSAGE = "• Размер кэша поиска: ";
    public static final String CACHE_HIT_RATE_MESSAGE = "• Эффективность кэша: %.2f%%\n";
    public static final String REQUEST_TIME_HEADER = "\nВРЕМЯ ВЫПОЛНЕНИЯ ЗАПРОСОВ (мс):";
    public static final String REQUEST_COUNTS_HEADER = "\nСТАТИСТИКА ЗАПРОСОВ:";

    // Общие сообщения
    public static final String LOGOUT_SUCCESS = "Выход из системы выполнен успешно.";
    public static final String EXIT_MESSAGE = "Завершение работы...";
    public static final String GOODBYE = "До свидания!";
    public static final String ERROR_PREFIX = "Ошибка: ";
    public static final String INVALID_INPUT = "Неверный ввод.";

    // Меню
    public static final String[] ADMIN_MENU = {
            "1. Просмотреть все товары",
            "2. Поиск товаров",
            "3. Фильтрация товаров",
            "4. Добавить товар",
            "5. Редактировать товар",
            "6. Удалить товар",
            "7. Просмотреть логи аудита",
            "8. Просмотреть метрики системы",
            "9. Выйти из системы",
            "0. Завершить работу"
    };

    public static final String[] USER_MENU = {
            "1. Просмотреть все товары",
            "2. Поиск товаров",
            "3. Фильтрация товаров",
            "4. Выйти из системы",
            "0. Завершить работу"
    };
}