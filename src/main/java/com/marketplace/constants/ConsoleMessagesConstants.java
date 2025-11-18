package com.marketplace.constants;

import lombok.experimental.UtilityClass;

/**
 * Содержит все сообщения для пользовательского интерфейса консоли.
 */
@UtilityClass
public class ConsoleMessagesConstants {
    /**
     * Константы приветствия.
     */
    public String WELCOME_HEADER = "=== Сервис каталога товаров ===";
    public String WELCOME_MESSAGE = "Добро пожаловать в систему каталога маркетплейса!";

    /**
     * Константы входа в систему.
     */
    public String LOGIN_MENU_HEADER = "\n--- Вход в систему ---";
    public String PROMPT_USERNAME = "Имя пользователя: ";
    public String PROMPT_PASSWORD = "Пароль: ";
    public String LOGIN_SUCCESS = "Вход выполнен успешно! Добро пожаловать, ";
    public String LOGIN_FAILURE = "Неверные учетные данные. Попробуйте снова.";

    /**
     * Константы главного меню.
     */
    public String MAIN_MENU_HEADER = "\n=== Главное меню ===";
    public String CURRENT_USER = "Вы вошли как: ";
    public String PROMPT_MENU_CHOICE = "Выберите опцию: ";
    public String INVALID_CHOICE = "Неверный выбор. Пожалуйста, попробуйте снова.";

    /**
     * Константы товаров.
     */
    public String ALL_PRODUCTS_HEADER = "\n--- Все товары ---";
    public String SEARCH_HEADER = "\n--- Поиск товаров ---";
    public String PROMPT_SEARCH_KEYWORD = "Введите ключевое слово для поиска: ";
    public String INVALID_KEYWORD = "Неверное ключевое слово для поиска.";
    public String NO_PRODUCTS_FOUND = "Товары не найдены.";

    /**
     * Константы фильтрации.
     */
    public String FILTER_HEADER = "\n--- Фильтрация товаров ---";
    public String FILTER_BY_CATEGORY = "1. По категории";
    public String FILTER_BY_BRAND = "2. По бренду";
    public String FILTER_BY_PRICE = "3. По диапазону цен";
    public String PROMPT_FILTER_TYPE = "Выберите тип фильтра: ";
    public String INVALID_FILTER_CHOICE = "Неверный выбор.";
    public String CATEGORIES_HEADER = "\nДоступные категории:";
    public String PROMPT_CATEGORY_ID = "Введите ID категории: ";
    public String INVALID_CATEGORY_ID = "Неверный ID категории.";
    public String PROMPT_BRAND = "Введите название бренда: ";
    public String INVALID_BRAND = "Неверное название бренда.";
    public String PROMPT_MIN_PRICE = "Введите минимальную цену: ";
    public String PROMPT_MAX_PRICE = "Введите максимальную цену: ";
    public String INVALID_PRICE_RANGE = "Неверный диапазон цен.";

    /**
     * Константы добавления, редактирования и удаления.
     */
    public String ADD_PRODUCT_HEADER = "\n--- Добавление нового товара ---";
    public String PROMPT_PRODUCT_NAME = "Название товара: ";
    public String PROMPT_DESCRIPTION = "Описание: ";
    public String PROMPT_PRICE = "Цена: ";
    public String PROMPT_PRODUCT_BRAND = "Бренд: ";
    public String PROMPT_CATEGORY_ID_NEW = "ID категории: ";
    public String PROMPT_STOCK = "Количество на складе: ";
    public String INVALID_NUMERIC_INPUT = "Неверный числовой ввод.";
    public String PRODUCT_ADDED = "Товар успешно добавлен: ";
    public String EDIT_PRODUCT_HEADER = "\n--- Редактирование товара ---";
    public String CURRENT_PRODUCT = "Текущий товар: ";
    public String PRODUCT_UPDATED = "Товар успешно обновлен.";
    public String PRODUCT_UPDATE_FAILED = "Не удалось обновить товар.";
    public String DELETE_PRODUCT_HEADER = "\n--- Удаление товара ---";
    public String PROMPT_PRODUCT_ID_DELETE = "Введите ID товара для удаления: ";
    public String PROMPT_PRODUCT_ID_EDIT = "Введите ID товара для редактирования: ";
    public String PRODUCT_TO_DELETE = "Товар для удаления: ";
    public String CONFIRM_DELETE = "Вы уверены? (y/n): ";
    public String INVALID_PRODUCT_ID = "Неверный ID товара.";
    public String PRODUCT_DELETED = "Товар успешно удален.";
    public String PRODUCT_DELETE_FAILED = "Не удалось удалить товар.";

    /**
     * Константы аудита и метрик.
     */
    public String AUDIT_LOGS_HEADER = "\n--- Логи аудита ---";
    public String NO_AUDIT_LOGS = "Логи аудита не найдены.";
    public String METRICS_HEADER = "\n--- Метрики системы ---";
    public String BASIC_METRICS_HEADER = "ОСНОВНЫЕ МЕТРИКИ:";
    public String TOTAL_PRODUCTS_MESSAGE = "• Всего товаров: ";
    public String TOTAL_USERS = "• Всего пользователей: ";
    public String ACTIVE_USERS = "• Активных пользователей: ";
    public String PERFORMANCE_HEADER = "\nПРОИЗВОДИТЕЛЬНОСТЬ:";
    public String TOTAL_REQUESTS_MESSAGE = "• Всего запросов: ";
    public String SYSTEM_UPTIME_MESSAGE = "• Время работы системы: ";
    public String CACHE_HEADER = "\nКЭШ:";
    public String PRODUCT_CACHE_SIZE_MESSAGE = "• Размер кэша товаров: ";
    public String SEARCH_CACHE_SIZE_MESSAGE = "• Размер кэша поиска: ";
    public String CACHE_HIT_RATE_MESSAGE = "• Эффективность кэша: %.2f%%\n";
    public String REQUEST_TIME_HEADER = "\nВРЕМЯ ВЫПОЛНЕНИЯ ЗАПРОСОВ (мс):";
    public String REQUEST_COUNTS_HEADER = "\nСТАТИСТИКА ЗАПРОСОВ:";

    /**
     * Константы для общих сведений.
     */
    public String LOGOUT_SUCCESS = "Выход из системы выполнен успешно.";
    public String EXIT_MESSAGE = "Завершение работы...";
    public String GOODBYE = "До свидания!";
    public String ERROR_PREFIX = "Ошибка: ";
    public String INVALID_INPUT = "Неверный ввод.";

    /**
     * Константы меню.
     */
    public String[] ADMIN_MENU = {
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

    public String[] USER_MENU = {
            "1. Просмотреть все товары",
            "2. Поиск товаров",
            "3. Фильтрация товаров",
            "4. Выйти из системы",
            "0. Завершить работу"
    };
}