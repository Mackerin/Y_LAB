package com.marketplace.adapter.out;

import com.marketplace.application.port.out.UserRepository;
import com.marketplace.domain.model.User;
import com.marketplace.exceptions.DataAccessException;
import com.marketplace.exceptions.EntityNotFoundException;
import com.marketplace.repository.rowmappers.UserRowMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import static com.marketplace.constants.DbSchemaConstants.*;

/**
 * Реализация репозитория пользователей на основе JDBC. Обеспечивает CRUD-операции над пользователями в базе данных.
 * Использует {@link JdbcTemplate} для безопасного выполнения SQL-запросов и предотвращения SQL-инъекций.
 */
@Repository
@Transactional
public class JdbcUserRepository implements UserRepository {

    private final JdbcTemplate jdbcTemplate;
    private final UserRowMapper rowMapper;

    /**
     * Конструктор репозитория пользователей с внедрением зависимостей через Spring.
     *
     * @param jdbcTemplate экземпляр {@link JdbcTemplate} для выполнения SQL-операций
     * @param rowMapper    маппер для преобразования строк результата SQL-запроса в объекты {@link User}
     */
    @Autowired
    public JdbcUserRepository(JdbcTemplate jdbcTemplate, UserRowMapper rowMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.rowMapper = rowMapper;
    }

    /**
     * Находит пользователя по его идентификатору.
     *
     * @param id идентификатор пользователя
     * @return {@link Optional} с пользователем, если он найден и пустой, если нет
     * @throws DataAccessException если произошла ошибка при выполнении запроса
     */
    @Override
    public Optional<User> findById(Long id) {
        try {
            List<User> users = jdbcTemplate.query(USER_FIND_BY_ID, rowMapper, id);
            return users.isEmpty() ? Optional.empty() : Optional.of(users.get(0));
        } catch (Exception e) {
            throw new DataAccessException("Ошибка поиска пользователя по ID", e);
        }
    }

    /**
     * Находит пользователя по имени.
     *
     * @param username имя пользователя
     * @return {@link Optional} с пользователем, если он найден и пустой, если нет
     * @throws DataAccessException если произошла ошибка при выполнении запроса
     */
    @Override
    public Optional<User> findByUsername(String username) {
        try {
            List<User> users = jdbcTemplate.query(USER_FIND_BY_USERNAME, rowMapper, username);
            return users.isEmpty() ? Optional.empty() : Optional.of(users.get(0));
        } catch (Exception e) {
            throw new DataAccessException("Ошибка поиска пользователя по имени", e);
        }
    }

    /**
     * Возвращает всех пользователей из базы данных.
     *
     * @return список всех пользователей и пустой, если таблица пуста
     * @throws DataAccessException если произошла ошибка при выполнении запроса
     */
    @Override
    public List<User> findAll() {
        try {
            return jdbcTemplate.query(USER_FIND_ALL, rowMapper);
        } catch (Exception e) {
            throw new DataAccessException("Ошибка загрузки всех пользователей", e);
        }
    }

    /**
     * Возвращает общее количество пользователей в базе данных.
     *
     * @return число пользователей
     * @throws DataAccessException если произошла ошибка при выполнении запроса
     */
    @Override
    public long count() {
        try {
            Long count = jdbcTemplate.queryForObject(USER_COUNT, Long.class);
            return count != null ? count : 0L;
        } catch (Exception e) {
            throw new DataAccessException("Ошибка подсчёта пользователей", e);
        }
    }

    /**
     * Сохраняет пользователя в базу данных. Если у пользователя нет ID - выполняет вставку, если ID есть, то обновляет
     * существующую запись.
     *
     * @param user пользователь для сохранения (может быть новым или существующим)
     * @return сохранённый пользователь с присвоенным ID (если был новый)
     * @throws DataAccessException если произошла ошибка при взаимодействии с БД
     */
    @Override
    public User save(User user) {
        if (user.getId() == null) {
            return insert(user);
        } else {
            return update(user);
        }
    }

    /**
     * Вставляет нового пользователя в таблицу.
     *
     * @param user пользователь без ID
     * @return сохранённый пользователь с присвоенным ID
     * @throws DataAccessException если произошла ошибка при выполнении запроса
     */
    private User insert(User user) {
        try {
            KeyHolder keyHolder = new GeneratedKeyHolder();

            jdbcTemplate.update(connection -> {
                try {
                    PreparedStatement ps = connection.prepareStatement(USER_INSERT, new String[]{"id"});
                    setUserParameters(ps, user);
                    return ps;
                } catch (SQLException e) {
                    throw new DataAccessException("Ошибка подготовки SQL запроса", e);
                }
            }, keyHolder);

            Number key = keyHolder.getKey();
            if (key != null) {
                return new User(key.longValue(), user.getUsername(), user.getPassword(), user.getRole(), user.isActive());
            }
            throw new DataAccessException("Не удалось получить ID пользователя");

        } catch (Exception e) {
            throw new DataAccessException("Ошибка вставки пользователя", e);
        }
    }

    /**
     * Обновляет существующего пользователя по его ID. Выбрасывает {@link EntityNotFoundException}, если пользователь не
     * найден.
     *
     * @param user пользователь с установленным ID
     * @return обновлённый пользователь
     * @throws EntityNotFoundException если пользователь с таким ID не существует
     * @throws DataAccessException     если произошла ошибка при выполнении запроса
     */
    private User update(User user) {
        try {
            int updated = jdbcTemplate.update(USER_UPDATE,
                    user.getUsername(),
                    user.getPassword(),
                    user.getRole(),
                    user.isActive(),
                    user.getId()
            );

            if (updated == 0) {
                throw new EntityNotFoundException("Пользователь не найден для обновления");
            }
            return new User(user.getId(), user.getUsername(), user.getPassword(), user.getRole(), user.isActive());

        } catch (EntityNotFoundException e) {
            throw e;
        } catch (Exception e) {
            throw new DataAccessException("Ошибка обновления пользователя", e);
        }
    }

    /**
     * Устанавливает параметры PreparedStatement для вставки пользователя.
     *
     * @param ps   PreparedStatement, который нужно заполнить
     * @param user пользователь, данные которого нужно установить
     * @throws SQLException если возникла ошибка SQL
     */
    private void setUserParameters(PreparedStatement ps, User user) throws SQLException {
        ps.setString(1, user.getUsername());
        ps.setString(2, user.getPassword());
        ps.setString(3, user.getRole());
        ps.setBoolean(4, user.isActive());
    }
}