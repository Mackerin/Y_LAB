package com.marketplace.adapter.out;

import com.marketplace.application.port.out.UserRepository;
import com.marketplace.config.DatabaseConfig;
import com.marketplace.domain.model.User;
import com.marketplace.exceptions.DataAccessException;
import com.marketplace.exceptions.EntityNotFoundException;
import com.marketplace.repository.rowmappers.UserRowMapper;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static com.marketplace.constants.DbSchemaConstants.*;

/**
 * JDBC-реализация репозитория для управления пользователями.
 * Выполняет операции CRUD с таблицей entity.users.
 * Подключение к БД через защищённый метод getConnection(),
 * что позволяет переопределять его в интеграционных тестах.
 */
public class JdbcUserRepository implements UserRepository {

    private final UserRowMapper rowMapper;

    /**
     * Создаёт репозиторий пользователей с указанным маппером.
     *
     * @param rowMapper маппер для преобразования ResultSet в объекты {@link User}
     */
    public JdbcUserRepository(UserRowMapper rowMapper) {
        this.rowMapper = rowMapper;
    }

    /**
     * Находит пользователя по его идентификатору.
     *
     * @param id идентификатор пользователя
     * @return Optional с пользователем, если найден, и пустой - если нет
     * @throws DataAccessException ошибка выполнения SQL-запроса
     */
    @Override
    public Optional<User> findById(Long id) {
        return executeForObject(USER_FIND_BY_ID, id);
    }

    /**
     * Находит пользователя по имени.
     *
     * @param username имя пользователя
     * @return Optional с пользователем, если найден, и пустой - если нет
     * @throws DataAccessException ошибка выполнения SQL-запроса
     */
    @Override
    public Optional<User> findByUsername(String username) {
        return executeForObject(USER_FIND_BY_USERNAME, username);
    }

    /**
     * Получает всех пользователей из базы данных.
     *
     * @return список всех пользователей
     * @throws DataAccessException ошибка выполнения SQL-запроса
     */
    @Override
    public List<User> findAll() {
        return executeQuery(USER_FIND_ALL);
    }

    /**
     * Возвращает общее количество пользователей в системе.
     *
     * @return количество записей в таблице entity.users
     * @throws DataAccessException ошибка выполнения SQL-запроса
     */
    @Override
    public long count() {
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(USER_COUNT);
             ResultSet rs = stmt.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка подсчёта пользователей", e);
        }
    }

    /**
     * Сохраняет пользователя в базу данных. Если у пользователя отсутствует ID - выполняется вставка.
     * В противном случае - обновление существующей записи.
     *
     * @param user пользователь для сохранения
     * @return сохранённый пользователь
     * @throws DataAccessException ошибка подключения или выполнения SQL-запроса
     */
    @Override
    public User save(User user) {
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                User saved = (user.getId() == null) ? insert(conn, user) : update(conn, user);
                conn.commit();
                return saved;
            } catch (SQLException e) {
                conn.rollback();
                throw new DataAccessException("Ошибка сохранения пользователя", e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка подключения к БД", e);
        }
    }

    /**
     * Вставляет нового пользователя в базу данных. ID генерируется автоматически с помощью sequence.
     *
     * @param conn соединение с БД
     * @param user пользователь для вставки
     * @return сохранённый пользователь с присвоенным ID
     * @throws SQLException ошибка выполнения SQL-запроса
     */
    private User insert(Connection conn, User user) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(USER_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            setUserParameters(stmt, user);

            if (stmt.executeUpdate() == 0) {
                throw new SQLException("Пользователь не вставлен");
            }

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    return new User(
                            keys.getLong(1),
                            user.getUsername(),
                            user.getPassword(),
                            user.getRole(),
                            user.isActive()
                    );
                } else {
                    throw new SQLException("ID не сгенерирован");
                }
            }
        }
    }

    /**
     * Обновляет существующего пользователя в базе данных.
     *
     * @param conn соединение с БД
     * @param user пользователь с установленным ID и новыми данными
     * @return обновлённый пользователь
     * @throws SQLException            ошибка выполнения SQL-запроса
     * @throws EntityNotFoundException ошибка если пользователь не найден
     */
    private User update(Connection conn, User user) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(USER_UPDATE)) {
            setUserParameters(stmt, user);
            stmt.setLong(5, user.getId());

            if (stmt.executeUpdate() == 0) {
                throw new EntityNotFoundException("Пользователь не найден для обновления");
            }
            return new User(user.getId(), user.getUsername(), user.getPassword(), user.getRole(), user.isActive());
        }
    }

    /**
     * Устанавливает общие параметры пользователя в PreparedStatement.
     *
     * @param stmt PreparedStatement
     * @param user пользователь, чьи данные нужно установить
     * @throws SQLException ошибка при установке параметров
     */
    private void setUserParameters(PreparedStatement stmt, User user) throws SQLException {
        stmt.setString(1, user.getUsername());
        stmt.setString(2, user.getPassword());
        stmt.setString(3, user.getRole());
        stmt.setBoolean(4, user.isActive());
    }

    /**
     * Вспомогательный метод для выполнения SQL-запросов, возвращающих один объект.
     *
     * @param sql   SQL-запрос с параметром
     * @param param значение параметра
     * @return Optional с объектом или пустой
     * @throws DataAccessException ошибка выполнения запроса
     */
    private Optional<User> executeForObject(String sql, Object param) {
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setObject(1, param);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return Optional.of(rowMapper.mapRow(rs, 1));
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка выполнения запроса", e);
        }
    }

    /**
     * Вспомогательный метод для выполнения SQL-запросов, возвращающих список объектов.
     *
     * @param sql    SQL-запрос
     * @param params параметры для подстановки в запрос
     * @return список объектов {@link User}
     * @throws DataAccessException ошибка выполнения запроса
     */
    private List<User> executeQuery(String sql, Object... params) {
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                stmt.setObject(i + 1, params[i]);
            }
            ResultSet rs = stmt.executeQuery();
            return mapToList(rs, rowMapper);
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка выполнения запроса", e);
        }
    }

    /**
     * Преобразует {@link ResultSet} в список объектов {@link User}.
     *
     * @param rs     результат выполнения SQL-запроса
     * @param mapper маппер для преобразования строк
     * @return список пользователей
     * @throws SQLException ошибка чтения из ResultSet
     */
    private List<User> mapToList(ResultSet rs, UserRowMapper mapper) throws SQLException {
        List<User> list = new ArrayList<>();
        int rowNum = 0;
        while (rs.next()) {
            list.add(mapper.mapRow(rs, ++rowNum));
        }
        return list;
    }

    /**
     * Получает подключение к БД. Может быть переопределён в интеграционных тестах.
     *
     * @return активное соединение с базой данных
     * @throws SQLException при ошибке создания подключения
     */
    protected Connection getConnection() throws SQLException {
        return new DatabaseConfig().getConnection();
    }
}