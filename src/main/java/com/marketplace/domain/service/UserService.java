package com.marketplace.domain.service;

import com.marketplace.annotation.Auditable;
import com.marketplace.annotation.LogExecutionTime;
import com.marketplace.application.port.in.UserUseCase;
import com.marketplace.application.port.out.UserRepository;
import com.marketplace.domain.model.User;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static com.marketplace.constants.UserConstants.ADMIN_ROLE;
import static com.marketplace.constants.ValidationMessagesConstants.PASSWORD_EMPTY;
import static com.marketplace.constants.ValidationMessagesConstants.USERNAME_EMPTY;

/**
 * Сервис управления пользователями и сессиями. Обеспечивает аутентификацию, управление сессией и проверку прав доступа.
 */
public class UserService implements UserUseCase {
    private final UserRepository userRepository;
    private User currentUser;
    private final AtomicInteger activeUsers = new AtomicInteger(0);

    /**
     * Конструктор сервиса пользователей с заданным репозиторием.
     *
     * @param userRepository репозиторий для доступа к данным пользователей
     */
    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Выполняет аутентификацию пользователя по имени и паролю. При успешной аутентификации устанавливает
     * текущего пользователя и увеличивает счётчик активных пользователей.
     *
     * @param username имя пользователя
     * @param password пароль
     * @return true, если аутентификация успешна и пользователь активен
     * @throws IllegalArgumentException если логин или пароль пусты
     */
    @Auditable(action = "ВХОД", entityType = "User")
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
     * {@inheritDoc}
     */
    @Auditable(action = "ВЫХОД", entityType = "User")
    @LogExecutionTime
    @Override
    public void logout() {
        if (currentUser != null) {
            activeUsers.decrementAndGet();
            currentUser = null;
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isLoggedIn() {
        return currentUser != null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isAdmin() {
        return currentUser != null && ADMIN_ROLE.equals(currentUser.getRole());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public User getCurrentUser() {
        return currentUser;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getCurrentUsername() {
        return currentUser != null ? currentUser.getUsername() : null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Long getCurrentUserId() {
        return currentUser != null ? currentUser.getId() : null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int getTotalUsers() {
        return Math.toIntExact(userRepository.count());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int getActiveUsersCount() {
        return activeUsers.get();
    }

    /**
     * Проверяет корректность учётных данных.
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
}