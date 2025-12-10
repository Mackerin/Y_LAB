package com.marketplace.service;

import com.marketplace.application.port.in.UserUseCase;
import com.marketplace.application.port.out.UserRepository;
import com.marketplace.domain.model.User;
import com.marketplace.logging.annotation.LogExecutionTime;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static com.marketplace.constants.UserConstants.ADMIN_ROLE;
import static com.marketplace.constants.ValidationMessagesConstants.PASSWORD_EMPTY;
import static com.marketplace.constants.ValidationMessagesConstants.USERNAME_EMPTY;

/**
 * Сервис для управления пользователями и аутентификацией. Обеспечивает вход/выход из системы, проверку прав и получение
 * информации о текущем пользователе.
 */
@Service
@Transactional
public class UserService implements UserUseCase {

    private final UserRepository userRepository;
    private User currentUser;
    private final AtomicInteger activeUsers = new AtomicInteger(0);

    /**
     * Конструктор сервиса пользователей с внедрением зависимости через Spring.
     *
     * @param userRepository репозиторий для доступа к данным пользователей
     */
    @Autowired
    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Выполняет аутентификацию пользователя по имени и паролю. При успешной аутентификации устанавливает текущего
     * пользователя и увеличивает счётчик активных пользователей.
     *
     * @param username имя пользователя
     * @param password пароль
     * @return true, если аутентификация успешна и false - если учётные данные неверны или пользователь неактивен
     */
    @LogExecutionTime
    @Override
    public boolean login(String username, String password) {
        validateCredentials(username, password);

        Optional<User> userOpt = userRepository.findByUsername(username);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            if (password.equals(user.getPassword()) && user.isActive()) {
                this.currentUser = user;
                activeUsers.incrementAndGet();
                return true;
            }
        }
        return false;
    }

    /**
     * Выполняет выход текущего пользователя из системы. Очищает сессию и уменьшает счётчик активных пользователей.
     */
    @LogExecutionTime
    @Override
    public void logout() {
        if (currentUser != null) {
            activeUsers.decrementAndGet();
            currentUser = null;
        }
    }

    /**
     * Проверяет, вошёл ли пользователь в систему.
     *
     * @return true, если есть активная сессия
     */
    @Override
    public boolean isLoggedIn() {
        return currentUser != null;
    }

    /**
     * Проверяет, является ли текущий пользователь администратором.
     *
     * @return true, если пользователь вошёл и имеет роль ADMIN
     */
    @Override
    public boolean isAdmin() {
        return currentUser != null && ADMIN_ROLE.equals(currentUser.getRole());
    }

    /**
     * Возвращает данные текущего вошедшего пользователя.
     *
     * @return объект пользователя или null, если пользователь не авторизован
     */
    @Override
    public User getCurrentUser() {
        return currentUser;
    }

    /**
     * Возвращает имя текущего пользователя.
     *
     * @return имя пользователя или null, если не авторизован
     */
    @Override
    public String getCurrentUsername() {
        return currentUser != null ? currentUser.getUsername() : null;
    }

    /**
     * Возвращает идентификатор текущего пользователя.
     *
     * @return ID пользователя или null, если не авторизован
     */
    @Override
    public Long getCurrentUserId() {
        return currentUser != null ? currentUser.getId() : null;
    }

    /**
     * Возвращает общее количество зарегистрированных пользователей.
     *
     * @return число пользователей в системе
     */
    @Override
    public int getTotalUsers() {
        return Math.toIntExact(userRepository.count());
    }

    /**
     * Возвращает количество активных пользователей.
     *
     * @return число активных пользователей
     */
    @Override
    public int getActiveUsersCount() {
        return activeUsers.get();
    }

    /**
     * Получает пользователя по его идентификатору.
     *
     * @param id идентификатор пользователя
     * @return объект пользователя
     * @throws IllegalArgumentException если пользователь не найден
     */
    @LogExecutionTime
    public User getUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Пользователь не найден"));
    }

    /**
     * Валидирует учётные данные - имя пользователя и пароль не должны быть пустыми.
     *
     * @param username имя пользователя
     * @param password пароль
     * @throws IllegalArgumentException если логин или пароль пусты
     */
    private void validateCredentials(String username, String password) {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException(USERNAME_EMPTY);
        }
        if (password == null || password.trim().isEmpty()) {
            throw new IllegalArgumentException(PASSWORD_EMPTY);
        }
    }

    /**
     * Генерирует временный токен для пользователя. Формат - token_username_timestamp.
     *
     * @param username имя пользователя
     * @return сгенерированный токен
     */
    public String generateToken(String username) {
        return "token_" + username + "_" + System.currentTimeMillis();
    }
}