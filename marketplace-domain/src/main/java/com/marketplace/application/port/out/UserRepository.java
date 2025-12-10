package com.marketplace.application.port.out;

import com.marketplace.domain.model.User;

import java.util.List;
import java.util.Optional;

/**
 * Выходной порт для операций сохранения пользователей.
 * Определяет контракт для доступа к данным пользователей.
 */
public interface UserRepository {

    /**
     * Сохраняет пользователя в хранилище.
     *
     * @param user пользователь для сохранения
     * @return сохранённый пользователь
     */
    User save(User user);

    /**
     * Находит пользователя по имени.
     *
     * @param username имя пользователя для поиска
     * @return Optional с пользователем, если найден
     */
    Optional<User> findByUsername(String username);

    /**
     * Находит пользователя по идентификатору.
     *
     * @param id идентификатор пользователя
     * @return Optional с пользователем, если найден
     */
    Optional<User> findById(Long id);

    /**
     * Возвращает список всех пользователей.
     *
     * @return список всех пользователей
     */
    List<User> findAll();

    /**
     * Возвращает общее количество пользователей в системе.
     *
     * @return количество пользователей
     */
    long count();
}