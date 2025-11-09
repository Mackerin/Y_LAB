package com.marketplace.adapter.out;

import com.marketplace.application.port.out.UserRepository;
import com.marketplace.domain.model.User;

import java.util.*;

/**
 * In-memory реализация репозитория пользователей.
 * Хранит пользователей в двух HashMap для быстрого доступа по ID и имени.
 */
public class InMemoryUserRepository implements UserRepository {
    private final Map<Long, User> users = new HashMap<>();
    private final Map<String, User> usersByUsername = new HashMap<>();
    private Long nextId = 1L;

    /**
     * Загружает пользователей из внешнего источника.
     *
     * @param users список пользователей для загрузки
     */
    public void loadUsers(List<User> users) {
        this.users.clear();
        this.usersByUsername.clear();
        for (User user : users) {
            if (user.getId() != null && user.getUsername() != null) {
                this.users.put(user.getId(), user);
                this.usersByUsername.put(user.getUsername(), user);
                if (user.getId() >= nextId) {
                    nextId = user.getId() + 1;
                }
            }
        }
    }

    /**
     * Возвращает всех пользователей для сохранения.
     *
     * @return список всех пользователей
     */
    public List<User> getAllUsersForPersistence() {
        return new ArrayList<>(users.values());
    }

    /**
     * Сохраняет пользователя (добавляет нового или обновляет существующего).
     *
     * @param user пользователь для сохранения
     * @return сохранённый пользователь
     */
    @Override
    public User save(User user) {
        if (user.getId() == null) {
            user.setId(nextId++);
        }
        users.put(user.getId(), user);
        if (user.getUsername() != null) {
            usersByUsername.put(user.getUsername(), user);
        }
        return user;
    }

    /**
     * Находит пользователя по имени.
     *
     * @param username имя пользователя
     * @return Optional с пользователем или пустой Optional
     */
    @Override
    public Optional<User> findByUsername(String username) {
        if (username == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(usersByUsername.get(username));
    }

    /**
     * Находит пользователя по ID.
     *
     * @param id идентификатор пользователя
     * @return Optional с пользователем или пустой Optional
     */
    @Override
    public Optional<User> findById(Long id) {
        return Optional.ofNullable(users.get(id));
    }
}