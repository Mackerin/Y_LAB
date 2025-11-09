package com.marketplace.adapter.out;

import com.marketplace.domain.model.Product;
import com.marketplace.domain.model.User;
import com.marketplace.domain.model.AuditLog;
import com.marketplace.domain.model.Category;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import static com.marketplace.constants.PersistenceConstants.*;

/**
 * Реализация сохранения данных в текстовые файлы формата CSV.
 * Обеспечивает сохранение и загрузку данных между запусками приложения.
 */
public class FileDataPersistence {

    /**
     * Конструктор с вызовом метода создания директории.
     */
    public FileDataPersistence() {
        createDataDirectory();
    }

    /**
     * Создаёт директорию для хранения данных, если она не существует.
     */
    private void createDataDirectory() {
        try {
            Files.createDirectories(Paths.get(DATA_DIR));
        } catch (IOException e) {
            System.err.println(DIR_CREATE_ERROR + e.getMessage());
        }
    }

    /**
     * Сохраняет список товаров в CSV-файл.
     * Формат: id;name;description;price;brand;categoryId;categoryName;categoryDescription;stock
     *
     * @param products список товаров для сохранения
     */
    public void saveProducts(List<Product> products) {
        List<String> lines = new ArrayList<>();
        lines.add("id;name;description;price;brand;categoryId;categoryName;categoryDescription;stock");

        for (Product p : products) {
            if (p == null || p.getCategory() == null) continue;
            String line = String.format(java.util.Locale.US, "%d;%s;%s;%.2f;%s;%d;%s;%s;%d",
                    p.getId(),
                    escape(p.getName()),
                    escape(p.getDescription()),
                    p.getPrice(),
                    escape(p.getBrand()),
                    p.getCategory().getId(),
                    escape(p.getCategory().getName()),
                    escape(p.getCategory().getDescription()),
                    p.getStockQuantity()
            );
            lines.add(line);
        }

        try {
            Files.write(Paths.get(PRODUCTS_FILE), lines);
            System.out.println(PRODUCTS_SAVED + products.size());
        } catch (IOException e) {
            System.err.println(IO_ERROR_SAVE_PRODUCTS + e.getMessage());
        }
    }

    /**
     * Загружает список товаров из CSV-файла.
     *
     * @return список загруженных товаров или пустой список при ошибке
     */
    public List<Product> loadProducts() {
        File file = new File(PRODUCTS_FILE);
        if (!file.exists()) {
            System.out.println(PRODUCTS_FILE_NOT_FOUND);
            return new ArrayList<>();
        }

        try {
            List<String> lines = Files.readAllLines(Paths.get(PRODUCTS_FILE));
            List<Product> products = new ArrayList<>();

            for (int i = 1; i < lines.size(); i++) {
                String line = lines.get(i);
                if (line.trim().isEmpty()) continue;

                String[] parts = line.split(";", -1);
                if (parts.length < 9) {
                    System.err.println("Пропущена некорректная строка в products.csv: " + line);
                    continue;
                }

                try {
                    Long id = parseLong(parts[0]);
                    String name = unescape(parts[1]);
                    String description = unescape(parts[2]);
                    Double price = parseDouble(parts[3]);
                    String brand = unescape(parts[4]);
                    Long categoryId = parseLong(parts[5]);
                    String categoryName = unescape(parts[6]);
                    String categoryDesc = unescape(parts[7]);
                    Integer stock = parseInt(parts[8]);

                    Category category = new Category(categoryId, categoryName, categoryDesc);
                    Product product = new Product(id, name, description, price, brand, category, stock);
                    products.add(product);
                } catch (Exception e) {
                    System.err.println("Ошибка парсинга строки товара: " + line + " — " + e.getMessage());
                }
            }

            System.out.println(PRODUCTS_LOADED + products.size());
            return products;
        } catch (IOException e) {
            System.err.println(IO_ERROR_READ + e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * Сохраняет список пользователей в CSV-файл.
     * Формат: id;username;password;role;isActive
     *
     * @param users список пользователей для сохранения
     */
    public void saveUsers(List<User> users) {
        List<String> lines = new ArrayList<>();
        lines.add("id;username;password;role;isActive");

        for (User u : users) {
            if (u == null) continue;
            String line = String.format("%d;%s;%s;%s;%b",
                    u.getId(),
                    escape(u.getUsername()),
                    escape(u.getPassword()),
                    escape(u.getRole()),
                    u.isActive()
            );
            lines.add(line);
        }

        try {
            Files.write(Paths.get(USERS_FILE), lines);
            System.out.println(USERS_SAVED + users.size());
        } catch (IOException e) {
            System.err.println(IO_ERROR_SAVE_USERS + e.getMessage());
        }
    }

    /**
     * Загружает список пользователей из CSV-файла.
     *
     * @return список загруженных пользователей или пустой список при ошибке
     */
    public List<User> loadUsers() {
        File file = new File(USERS_FILE);
        if (!file.exists()) {
            System.out.println(USERS_FILE_NOT_FOUND);
            return new ArrayList<>();
        }

        try {
            List<String> lines = Files.readAllLines(Paths.get(USERS_FILE));
            List<User> users = new ArrayList<>();

            for (int i = 1; i < lines.size(); i++) {
                String line = lines.get(i);
                if (line.trim().isEmpty()) continue;

                String[] parts = line.split(";", -1);
                if (parts.length < 5) {
                    System.err.println("Пропущена некорректная строка в users.csv: " + line);
                    continue;
                }

                try {
                    Long id = parseLong(parts[0]);
                    String username = unescape(parts[1]);
                    String password = unescape(parts[2]);
                    String role = unescape(parts[3]);
                    boolean isActive = Boolean.parseBoolean(parts[4]);

                    User user = new User(id, username, password, role);
                    user.setActive(isActive);
                    users.add(user);
                } catch (Exception e) {
                    System.err.println("Ошибка парсинга строки пользователя: " + line + " — " + e.getMessage());
                }
            }

            System.out.println(USERS_LOADED + users.size());
            return users;
        } catch (IOException e) {
            System.err.println(IO_ERROR_READ + e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * Сохраняет список записей аудита в CSV-файл.
     * Формат: username;action;details
     *
     * @param auditLogs список записей аудита для сохранения
     */
    public void saveAuditLogs(List<AuditLog> auditLogs) {
        List<String> lines = new ArrayList<>();
        lines.add("username;action;details");

        for (AuditLog log : auditLogs) {
            if (log == null) continue;
            String line = String.format("%s;%s;%s",
                    escape(log.getUsername()),
                    escape(log.getAction()),
                    escape(log.getDetails())
            );
            lines.add(line);
        }

        try {
            Files.write(Paths.get(AUDIT_FILE), lines);
            System.out.println(AUDIT_SAVED + auditLogs.size());
        } catch (IOException e) {
            System.err.println(IO_ERROR_SAVE_AUDIT + e.getMessage());
        }
    }

    /**
     * Загружает список записей аудита из CSV-файла.
     *
     * @return список загруженных записей или пустой список при ошибке
     */
    public List<AuditLog> loadAuditLogs() {
        File file = new File(AUDIT_FILE);
        if (!file.exists()) {
            System.out.println(AUDIT_FILE_NOT_FOUND);
            return new ArrayList<>();
        }

        try {
            List<String> lines = Files.readAllLines(Paths.get(AUDIT_FILE));
            List<AuditLog> auditLogs = new ArrayList<>();

            for (int i = 1; i < lines.size(); i++) {
                String line = lines.get(i);
                if (line.trim().isEmpty()) continue;

                String[] parts = line.split(";", -1);
                if (parts.length < 3) {
                    System.err.println("Пропущена некорректная строка в audit.csv: " + line);
                    continue;
                }

                try {
                    String username = unescape(parts[0]);
                    String action = unescape(parts[1]);
                    String details = unescape(parts[2]);

                    AuditLog log = new AuditLog(username, action, details);
                    auditLogs.add(log);
                } catch (Exception e) {
                    System.err.println("Ошибка парсинга строки аудита: " + line + " — " + e.getMessage());
                }
            }

            System.out.println(AUDIT_LOADED + auditLogs.size());
            return auditLogs;
        } catch (IOException e) {
            System.err.println(IO_ERROR_READ + e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * Экранирует точку с запятой в строке, чтобы избежать нарушения формата CSV.
     * Заменяет ";" на "\\;".
     *
     * @param s исходная строка
     * @return экранированная строка
     */
    private String escape(String s) {
        return s == null ? "" : s.replace(";", "\\;");
    }

    /**
     * Убирает экранирование точки с запятой из строки.
     * Заменяет "\\;" на ";".
     *
     * @param s экранированная строка
     * @return исходная строка
     */
    private String unescape(String s) {
        return s == null ? "" : s.replace("\\;", ";");
    }

    /**
     * Преобразует строку в значение типа Long.
     *
     * @param s строковое представление числа
     * @return объект Long или null, если строка пуста
     * @throws NumberFormatException если строка не может быть преобразована
     */
    private Long parseLong(String s) {
        return s == null || s.isEmpty() ? null : Long.parseLong(s.trim());
    }

    /**
     * Преобразует строку в значение типа Double.
     *
     * @param s строковое представление числа с десятичной точкой
     * @return объект Double или null, если строка пуста
     * @throws NumberFormatException если строка не может быть преобразована
     */
    private Double parseDouble(String s) {
        return s == null || s.isEmpty() ? null : Double.parseDouble(s.trim());
    }

    /**
     * Преобразует строку в значение типа Integer.
     *
     * @param s строковое представление целого числа
     * @return объект Integer или null, если строка пуста
     * @throws NumberFormatException если строка не может быть преобразована
     */
    private Integer parseInt(String s) {
        return s == null || s.isEmpty() ? null : Integer.parseInt(s.trim());
    }
}