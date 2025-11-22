package com.marketplace.context;

import com.marketplace.domain.model.User;

/**
 * Контекст текущего пользователя, привязанный к потоку выполнения. Используется для передачи информации об
 * аутентифицированном пользователе из сервлета в аспект аудита без передачи параметров через все слои.
 */
public final class UserContext {

    private static final ThreadLocal<User> currentUser = new ThreadLocal<>();

    /**
     * Устанавливает текущего пользователя для текущего потока.
     *
     * @param user объект пользователя или null, если не авторизован
     */
    public static void setCurrentUser(User user) {
        currentUser.set(user);
    }

    /**
     * Возвращает текущего пользователя для текущего потока.
     *
     * @return объект пользователя или null, если не установлен
     */
    public static User getCurrentUser() {
        return currentUser.get();
    }

    /**
     * Очищает контекст текущего пользователя для текущего потока. Обязательно вызывается после завершения HTTP-запроса
     * для предотвращения утечек памяти.
     */
    public static void clear() {
        currentUser.remove();
    }

    private UserContext() {
    }
}