package com.marketplace.audit.aspect;

import com.marketplace.application.port.in.AuditUseCase;
import com.marketplace.application.port.in.UserUseCase;
import com.marketplace.audit.annotation.Auditable;
import com.marketplace.domain.model.AuditLog;
import com.marketplace.domain.model.User;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Аспект для автоматического ведения журнала аудита на основе аннотации {@link Auditable}. Отслеживает вход и выход
 * пользователей. Работает через порты {@link AuditUseCase} и {@link UserUseCase}.
 */
@Aspect
@Component
public class AuditAspect {

    private static final Logger logger = LoggerFactory.getLogger(AuditAspect.class);

    private final AuditUseCase auditUseCase;
    private final UserUseCase userUseCase;

    /**
     * Создаёт экземпляр аспекта аудита с заданными портами для взаимодействия с доменной логикой.
     *
     * @param auditUseCase порт для сохранения записей аудита
     * @param userUseCase  порт для получения информации о текущем пользователе
     */
    public AuditAspect(AuditUseCase auditUseCase, UserUseCase userUseCase) {
        this.auditUseCase = auditUseCase;
        this.userUseCase = userUseCase;
    }

    /**
     * Перехватывает вызов любого метода, помеченного аннотацией {@link Auditable}. Выполняет запись аудита при успешном
     * завершении или при возникновении исключения.
     *
     * @param joinPoint точка соединения (вызываемый метод)
     * @param auditable аннотация с параметрами аудита
     * @return результат выполнения перехваченного метода
     * @throws Throwable если перехваченный метод выбрасывает исключение
     */
    @Around("@annotation(auditable)")
    public Object auditMethod(ProceedingJoinPoint joinPoint, Auditable auditable) throws Throwable {
        String methodName = joinPoint.getSignature().getName();
        String className = joinPoint.getTarget().getClass().getSimpleName();

        logger.debug("Аудит метода: {}.{} с действием: {}", className, methodName, auditable.action());

        try {
            Object result = joinPoint.proceed();
            auditSuccessfulAction(joinPoint, auditable, result);
            return result;
        } catch (Exception e) {
            auditFailedAction(joinPoint, auditable, e);
            throw e;
        }
    }

    /**
     * Точка среза для перехвата вызовов метода входа пользователя в систему.
     */
    @Pointcut("execution(* com.marketplace.application.port.in.UserUseCase.login(..))")
    public void userLogin() {
    }

    /**
     * Точка среза для перехвата вызовов метода выхода пользователя из системы.
     */
    @Pointcut("execution(* com.marketplace.application.port.in.UserUseCase.logout(..))")
    public void userLogout() {
    }

    /**
     * Перехватывает вызов метода входа, и записывает событие аудита при успешной аутентификации.
     *
     * @param joinPoint точка соединения
     * @return результат вызова метода
     * @throws Throwable если метод выбрасывает исключение
     */
    @Around("userLogin()")
    public Object auditUserLogin(ProceedingJoinPoint joinPoint) throws Throwable {
        Object[] args = joinPoint.getArgs();
        String username = (String) args[0];

        Object result = joinPoint.proceed();

        if (result instanceof Boolean success && success) {
            try {
                User user = userUseCase.getCurrentUser();
                if (user != null) {
                    logAction(user.getId(), user.getUsername(), "ВХОД",
                            "User", user.getId(), "Пользователь вошел в систему: " + user.getUsername());
                }
            } catch (Exception e) {
                logger.warn("Не удалось записать аудит входа: {}", e.getMessage());
            }
        }

        return result;
    }

    /**
     * Перехватывает вызов метода выхода, и записывает событие аудита при выходе пользователя.
     *
     * @param joinPoint точка соединения
     * @return результат вызова метода
     * @throws Throwable если метод выбрасывает исключение
     */
    @Around("userLogout()")
    public Object auditUserLogout(ProceedingJoinPoint joinPoint) throws Throwable {
        User userBeforeLogout = userUseCase.getCurrentUser();

        Object result = joinPoint.proceed();

        try {
            if (userBeforeLogout != null) {
                logAction(userBeforeLogout.getId(), userBeforeLogout.getUsername(), "ВЫХОД",
                        "User", userBeforeLogout.getId(), "Пользователь вышел из системы: " +
                                userBeforeLogout.getUsername());
            }
        } catch (Exception e) {
            logger.warn("Не удалось записать аудит выхода: {}", e.getMessage());
        }

        return result;
    }

    /**
     * Выполняет запись успешного действия.
     *
     * @param joinPoint точка соединения
     * @param auditable аннотация с метаданными аудита
     * @param result    результат выполнения метода
     */
    private void auditSuccessfulAction(JoinPoint joinPoint, Auditable auditable, Object result) {
        try {
            Long entityId = extractEntityId(joinPoint, result);
            String description = buildDescription(joinPoint, auditable, result);
            logAction(getCurrentUserId(), getCurrentUsername(), auditable.action(),
                    auditable.entityType(), entityId, description);
        } catch (Exception e) {
            logger.error("Ошибка при записи успешного действия в аудит: {}", e.getMessage());
        }
    }

    /**
     * Выполняет запись неудачного действия (с исключением).
     *
     * @param joinPoint точка соединения
     * @param auditable аннотация с метаданными аудита
     * @param exception исключение, выброшенное методом
     */
    private void auditFailedAction(JoinPoint joinPoint, Auditable auditable, Exception exception) {
        try {
            String description = "Failed: " + auditable.action() + " - " + exception.getMessage();
            logAction(getCurrentUserId(), getCurrentUsername(), auditable.action() + "_FAILED",
                    auditable.entityType(), null, description);
        } catch (Exception e) {
            logger.error("Ошибка при записи неудачного действия в аудит: {}", e.getMessage());
        }
    }

    /**
     * Сохраняет запись аудита через доменный порт {@link AuditUseCase}.
     *
     * @param userId      идентификатор пользователя
     * @param username    имя пользователя
     * @param action      тип действия
     * @param entityType  тип сущности
     * @param entityId    идентификатор сущности (может быть null)
     * @param description текстовое описание события
     */
    private void logAction(Long userId, String username, String action, String entityType, Long entityId,
                           String description) {
        if (userId == null) {
            logger.debug("Пропуск записи аудита - отсутствует контекст пользователя");
            return;
        }

        try {
            AuditLog auditLog = new AuditLog(userId, username, action, entityType, entityId);
            logger.debug("✅ Запись аудита сохранена: {} - {} - {}", action, description, username);
            auditUseCase.saveAuditLog(auditLog);
        } catch (Exception e) {
            logger.error("❌ Ошибка сохранения записи аудита: {}", e.getMessage());
        }
    }

    /**
     * Пытается извлечь идентификатор сущности из аргументов метода или его результата. Использует эвристику на основе
     * наличия метода getId() или прямого значения типа Long.
     *
     * @param joinPoint точка соединения
     * @param result    результат выполнения метода
     * @return идентификатор сущности или null, если не удалось определить
     */
    private Long extractEntityId(JoinPoint joinPoint, Object result) {
        if (result != null) {
            try {
                if (result instanceof Boolean) {
                    Object[] args = joinPoint.getArgs();
                    if (args != null && args.length > 0 && args[0] instanceof Long) {
                        return (Long) args[0];
                    }
                }

                java.lang.reflect.Method getIdMethod = result.getClass().getMethod("getId");
                Object id = getIdMethod.invoke(result);
                return id instanceof Long ? (Long) id : null;
            } catch (Exception ignored) {
            }
        }

        Object[] args = joinPoint.getArgs();
        if (args != null && args.length > 0) {
            for (Object arg : args) {
                if (arg != null) {
                    try {
                        if (arg instanceof Long) {
                            return (Long) arg;
                        }
                        java.lang.reflect.Method getIdMethod = arg.getClass().getMethod("getId");
                        Object id = getIdMethod.invoke(arg);
                        if (id instanceof Long) {
                            return (Long) id;
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
        }
        return null;
    }

    /**
     * Формирует текстовое описание события аудита на основе метаданных аннотации и сигнатуры метода.
     *
     * @param joinPoint точка соединения
     * @param auditable аннотация с параметрами аудита
     * @param result    результат выполнения метода
     * @return описание события
     */
    private String buildDescription(JoinPoint joinPoint, Auditable auditable, Object result) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        String methodName = signature.getMethod().getName();
        return String.format("%s executed - Method: %s, Entity: %s",
                auditable.action(), methodName, auditable.entityType());
    }

    /**
     * Получает идентификатор текущего пользователя через порт {@link UserUseCase}. В случае ошибки возвращает null.
     *
     * @return идентификатор пользователя или null
     */
    private Long getCurrentUserId() {
        try {
            User user = userUseCase.getCurrentUser();
            return user != null ? user.getId() : null;
        } catch (Exception e) {
            logger.debug("Не удалось получить ID текущего пользователя: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Получает имя текущего пользователя через порт {@link UserUseCase}.
     *
     * @return имя пользователя или "anonymous"
     */
    private String getCurrentUsername() {
        try {
            User user = userUseCase.getCurrentUser();
            return user != null ? user.getUsername() : "anonymous";
        } catch (Exception e) {
            logger.debug("Не удалось получить имя текущего пользователя: {}", e.getMessage());
            return "anonymous";
        }
    }
}