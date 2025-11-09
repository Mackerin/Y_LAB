package com.marketplace.domain.service;

import com.marketplace.application.port.in.UserUseCase;
import com.marketplace.application.port.out.UserRepository;
import com.marketplace.domain.model.User;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static com.marketplace.constants.UserConstants.*;
import static com.marketplace.constants.ValidationMessagesConstants.PASSWORD_EMPTY;
import static com.marketplace.constants.ValidationMessagesConstants.USERNAME_EMPTY;

/**
 * Доменный сервис для бизнес-логики, связанной с пользователями.
 * Реализует интерфейс UserUseCase и управляет аутентификацией и авторизацией.
 */
public class UserService implements UserUseCase {
    private final UserRepository userRepository;
    private User currentUser;
    private final AtomicInteger activeUsers = new AtomicInteger(0);

    /**
     * Конструктор UserService с зависимостью от репозитория пользователей.
     *
     * @param userRepository реализация репозитория пользователей
     */
    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
        initializeDefaultUsers();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean login(String username, String password) {
        validateCredentials(username, password);

        Optional<User> user = userRepository.findByUsername(username);
        if (user.isPresent() && user.get().getPassword().equals(password) && user.get().isActive()) {
            this.currentUser = user.get();
            activeUsers.incrementAndGet();
            return true;
        }
        return false;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void logout() {
        if (currentUser != null) {
            activeUsers.decrementAndGet();
        }
        this.currentUser = null;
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
    public String getCurrentUsername() {
        return currentUser != null ? currentUser.getUsername() : null;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int getTotalUsers() {
        return 2;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int getActiveUsersCount() {
        return activeUsers.get();
    }

    /**
     * Инициализирует пользователей по умолчанию.
     */
    private void initializeDefaultUsers() {
        userRepository.save(new User(ADMIN_ID, ADMIN_USERNAME, ADMIN_PASSWORD, ADMIN_ROLE));
        userRepository.save(new User(USER_ID, USER_USERNAME, USER_PASSWORD, USER_ROLE));
    }

    /**
     * Проверяет корректность учётных данных.
     *
     * @param username имя пользователя
     * @param password пароль
     * @throws IllegalArgumentException если имя или пароль пустые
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