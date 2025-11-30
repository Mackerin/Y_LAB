package com.marketplace.adapter.out;

import com.marketplace.application.port.out.AuditRepository;
import com.marketplace.domain.model.AuditLog;
import com.marketplace.exceptions.DataAccessException;
import com.marketplace.repository.rowmappers.AuditLogRowMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.util.List;

import static com.marketplace.constants.DbSchemaConstants.*;

/**
 * Реализация репозитория аудита на основе JDBC. Обеспечивает сохранение и извлечение записей журнала аудита из базы
 * данных. Использует {@link JdbcTemplate} для безопасного выполнения SQL-запросов и предотвращения SQL-инъекций.
 */
@Repository
public class JdbcAuditRepository implements AuditRepository {

    private final JdbcTemplate jdbcTemplate;
    private final AuditLogRowMapper rowMapper;

    /**
     * Конструктор репозитория аудита с внедрением зависимостей через Spring.
     *
     * @param jdbcTemplate экземпляр {@link JdbcTemplate} для выполнения SQL-операций
     * @param rowMapper    маппер для преобразования строк результата SQL-запроса в объекты {@link AuditLog}
     */
    @Autowired
    public JdbcAuditRepository(JdbcTemplate jdbcTemplate, AuditLogRowMapper rowMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.rowMapper = rowMapper;
    }

    /**
     * Сохраняет запись аудита в базу данных, и возвращает объект с присвоенным идентификатором. В случае ошибки
     * обёртывает исключение в {@link DataAccessException}.
     *
     * @param auditLog запись аудита для сохранения
     * @return сохранённая запись с присвоенным id
     * @throws DataAccessException если произошла ошибка при взаимодействии с БД
     */
    @Override
    public AuditLog save(AuditLog auditLog) {
        try {
            KeyHolder keyHolder = new GeneratedKeyHolder();

            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(AUDIT_INSERT, new String[]{"id"});
                ps.setLong(1, auditLog.getUserId());
                ps.setString(2, auditLog.getUsername());
                ps.setString(3, auditLog.getAction());
                ps.setString(4, auditLog.getEntityType());
                ps.setLong(5, auditLog.getEntityId());
                ps.setTimestamp(6, Timestamp.valueOf(auditLog.getTimestamp()));
                return ps;
            }, keyHolder);

            Number key = keyHolder.getKey();
            if (key != null) {
                return auditLog.withId(key.longValue());
            }
            throw new DataAccessException("Не удалось получить ID записи аудита");

        } catch (Exception e) {
            throw new DataAccessException("Ошибка сохранения аудита", e);
        }
    }

    /**
     * Находит все записи аудита, связанные с указанным пользователем, по его идентификатору.
     *
     * @param userId идентификатор пользователя
     * @return список записей аудита и пустой список, если записей нет
     * @throws DataAccessException если произошла ошибка при выполнении запроса
     */
    @Override
    public List<AuditLog> findByUserId(Long userId) {
        try {
            return jdbcTemplate.query(AUDIT_FIND_BY_USER_ID, rowMapper, userId);
        } catch (Exception e) {
            throw new DataAccessException("Ошибка поиска аудита по user ID", e);
        }
    }

    /**
     * Находит все записи аудита, связанные с указанным именем пользователя.
     *
     * @param username имя пользователя
     * @return список записей аудита и пустой список, если записей нет
     * @throws DataAccessException если произошла ошибка при выполнении запроса
     */
    @Override
    public List<AuditLog> findByUsername(String username) {
        try {
            return jdbcTemplate.query(AUDIT_FIND_BY_USERNAME, rowMapper, username);
        } catch (Exception e) {
            throw new DataAccessException("Ошибка поиска аудита по username", e);
        }
    }

    /**
     * Возвращает все записи журнала аудита из базы данных. Используется для административных операций и мониторинга.
     *
     * @return полный список записей аудита; пустой список, если таблица пуста
     * @throws DataAccessException если произошла ошибка при выполнении запроса
     */
    @Override
    public List<AuditLog> findAll() {
        try {
            return jdbcTemplate.query(AUDIT_FIND_ALL, rowMapper);
        } catch (Exception e) {
            throw new DataAccessException("Ошибка загрузки всех записей аудита", e);
        }
    }
}