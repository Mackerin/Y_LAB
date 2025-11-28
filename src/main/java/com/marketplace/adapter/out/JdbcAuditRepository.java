package com.marketplace.adapter.out;

import com.marketplace.application.port.out.AuditRepository;
import com.marketplace.config.DatabaseConfig;
import com.marketplace.domain.model.AuditLog;
import com.marketplace.exceptions.DataAccessException;
import com.marketplace.repository.rowmappers.AuditLogRowMapper;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

import static com.marketplace.constants.DbSchemaConstants.*;

/**
 * JDBC-реализация репозитория для журнала аудита.
 * Выполняет операции сохранения и поиска записей аудита в таблице service.audit_log.
 * Подключение к БД через защищённый метод getConnection(), что позволяет
 * переопределять его в интеграционных тестах для работы с Testcontainers.
 */
public class JdbcAuditRepository implements AuditRepository {

    private final AuditLogRowMapper rowMapper;

    /**
     * Создаёт репозиторий аудита с указанным маппером для преобразования строк ResultSet в объекты {@link AuditLog}.
     *
     * @param rowMapper маппер для преобразования данных из ResultSet в доменные объекты
     */
    public JdbcAuditRepository(AuditLogRowMapper rowMapper) {
        this.rowMapper = rowMapper;
    }

    /**
     * Сохраняет новую запись аудита в базу данных. Идентификатор записи генерируется автоматически с помощью sequence.
     *
     * @param auditLog запись аудита для сохранения
     * @return сохранённая запись с присвоенным идентификатором
     * @throws DataAccessException ошибка при взаимодействии с базой данных
     */
    @Override
    public AuditLog save(AuditLog auditLog) {
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(AUDIT_INSERT, Statement.RETURN_GENERATED_KEYS)) {

            setAuditLogParameters(stmt, auditLog);

            if (stmt.executeUpdate() == 0) {
                throw new DataAccessException("Не удалось сохранить запись аудита");
            }

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    return auditLog.withId(keys.getLong(1));
                } else {
                    throw new DataAccessException("Не удалось получить ID записи аудита");
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка сохранения аудита", e);
        }
    }

    /**
     * Находит все записи аудита, связанные с указанным пользователем по его идентификатору. Результат сортируется
     * по временной метке в порядке убывания.
     *
     * @param userId идентификатор пользователя
     * @return список записей аудита, отсортированный по времени
     * @throws DataAccessException ошибка при выполнении запроса
     */
    @Override
    public List<AuditLog> findByUserId(Long userId) {
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(AUDIT_FIND_BY_USER_ID)) {
            stmt.setLong(1, userId);
            return mapToList(stmt.executeQuery(), rowMapper);
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка поиска аудита по user ID", e);
        }
    }

    /**
     * Находит все записи аудита, связанные с указанным пользователем по его имени. Выполняется JOIN с
     * таблицей entity.users для получения актуального имени.
     *
     * @param username имя пользователя
     * @return список записей аудита, отсортированный по времени
     * @throws DataAccessException ошибка при выполнении запроса
     */
    @Override
    public List<AuditLog> findByUsername(String username) {
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(AUDIT_FIND_BY_USERNAME)) {
            stmt.setString(1, username);
            return mapToList(stmt.executeQuery(), rowMapper);
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка поиска аудита по username", e);
        }
    }

    /**
     * Получает все записи журнала аудита из базы данных. Результат сортируется по идентификатору в порядке возрастания.
     * Для каждой записи выполняется JOIN с таблицей пользователей для получения имени.
     *
     * @return список всех записей аудита, отсортированный по ID
     * @throws DataAccessException ошибка при выполнении запроса
     */
    @Override
    public List<AuditLog> findAll() {
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(AUDIT_FIND_ALL)) {
            return mapToList(stmt.executeQuery(), rowMapper);
        } catch (SQLException e) {
            throw new DataAccessException("Ошибка загрузки всех записей аудита", e);
        }
    }

    /**
     * Устанавливает параметры PreparedStatement для операции вставки записи аудита.
     *
     * @param stmt     PreparedStatement
     * @param auditLog запись аудита для сохранения
     * @throws SQLException ошибка при установке параметров
     */
    private void setAuditLogParameters(PreparedStatement stmt, AuditLog auditLog) throws SQLException {
        stmt.setLong(1, auditLog.getUserId());
        stmt.setString(2, auditLog.getUsername());
        stmt.setString(3, auditLog.getAction());
        stmt.setString(4, auditLog.getEntityType());
        stmt.setLong(5, auditLog.getEntityId());
        stmt.setTimestamp(6, Timestamp.valueOf(auditLog.getTimestamp()));
    }

    /**
     * Вспомогательный метод для преобразования ResultSet в список объектов {@link AuditLog}.
     *
     * @param rs     результат выполнения SQL-запроса
     * @param mapper маппер для преобразования строки ResultSet в объект
     * @return список объектов {@link AuditLog}
     * @throws SQLException ошибка при чтении данных из ResultSet
     */
    private List<AuditLog> mapToList(ResultSet rs, AuditLogRowMapper mapper) throws SQLException {
        List<AuditLog> list = new ArrayList<>();
        while (rs.next()) {
            list.add(mapper.mapRow(rs, rs.getRow()));
        }
        return list;
    }

    /**
     * Получает подключение к БД. Переопределяется в интеграционных тестах.
     *
     * @return активное соединение с базой данных
     * @throws SQLException ошибка при создании подключения
     */
    protected Connection getConnection() throws SQLException {
        return new DatabaseConfig().getConnection();
    }
}