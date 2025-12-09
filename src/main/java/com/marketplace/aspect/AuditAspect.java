package com.marketplace.aspect;

import com.marketplace.annotation.Auditable;
import com.marketplace.domain.model.AuditLog;
import com.marketplace.domain.model.User;
import com.marketplace.domain.service.AuditService;
import com.marketplace.domain.service.UserService;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Аспект для автоматического ведения журнала аудита на основе аннотации {@link Auditable}. Также отслеживает вход и
 * выход пользователей через pointcut’ы. Работает в связке с {@link AuditService} для сохранения записей.
 */
@Aspect
@Component
public class AuditAspect {

    private static final Logger logger = LoggerFactory.getLogger(AuditAspect.class);

    private final AuditService auditService;
    private final UserService userService;

    /**
     * Конструктор аспекта аудита с внедрением зависимостей через Spring.
     *
     * @param auditService сервис для сохранения записей аудита
     * @param userService  сервис для получения информации о текущем пользователе
     */
    @Autowired
    public AuditAspect(AuditService auditService, UserService userService) {
        this.auditService = auditService;
        this.userService = userService;
    }

    /**
     * Общий Pointcut для перехвата методов, помеченных аннотацией {@link Auditable}.
     *
     * @param joinPoint точка соединения (перехватываемый метод)
     * @param auditable аннотация с метаданными аудита
     * @return результат выполнения оригинального метода
     * @throws Throwable если метод выбрасывает исключение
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
     * Pointcut для перехвата метода входа пользователя.
     */
    @Pointcut("execution(* com.marketplace.domain.service.UserService.login(..))")
    public void userLogin() {
    }

    /**
     * Pointcut для перехвата метода выхода пользователя.
     */
    @Pointcut("execution(* com.marketplace.domain.service.UserService.logout(..))")
    public void userLogout() {
    }

    /**
     * Аудит успешного входа пользователя в систему. Записывает событие "ВХОД" только при успешной аутентификации.
     *
     * @param joinPoint точка соединения
     * @return результат вызова метода login
     * @throws Throwable если метод выбрасывает исключение
     */
    @Around("userLogin()")
    public Object auditUserLogin(ProceedingJoinPoint joinPoint) throws Throwable {
        Object[] args = joinPoint.getArgs();
        String username = (String) args[0];

        Object result = joinPoint.proceed();

        if (result instanceof Boolean success && success) {
            try {
                User user = userService.getCurrentUser();
                logAction(user.getId(), user.getUsername(), "ВХОД",
                        "User", user.getId(), "Пользователь вошел в систему: " + user.getUsername());
            } catch (Exception e) {
                logger.warn("Не удалось записать аудит входа: {}", e.getMessage());
            }
        }

        return result;
    }

    /**
     * Аудит выхода пользователя из системы. Записывает событие "ВЫХОД" на основе данных до выполнения logout.
     *
     * @param joinPoint точка соединения
     * @return результат вызова метода logout
     * @throws Throwable если метод выбрасывает исключение
     */
    @Around("userLogout()")
    public Object auditUserLogout(ProceedingJoinPoint joinPoint) throws Throwable {
        User userBeforeLogout = userService.getCurrentUser();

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
     * Выполняет запись неудачного действия.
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
     * Формирует и сохраняет запись аудита через {@link AuditService}.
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

            auditService.saveAuditLog(auditLog);

        } catch (Exception e) {
            logger.error("❌ Ошибка сохранения записи аудита: {}", e.getMessage());
        }
    }

    /**
     * Извлекает идентификатор сущности из результата или аргументов метода.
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
            } catch (Exception e) {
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
                    } catch (Exception e) {
                    }
                }
            }
        }
        return null;
    }

    /**
     * Формирует текстовое описание действия для отладки.
     */
    private String buildDescription(JoinPoint joinPoint, Auditable auditable, Object result) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        String methodName = signature.getMethod().getName();

        return String.format("%s executed - Method: %s, Entity: %s",
                auditable.action(), methodName, auditable.entityType());
    }

    /**
     * Возвращает ID текущего пользователя из контекста.
     */
    private Long getCurrentUserId() {
        try {
            User user = userService.getCurrentUser();
            return user != null ? user.getId() : null;
        } catch (Exception e) {
            logger.debug("Не удалось получить ID текущего пользователя: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Возвращает имя текущего пользователя из контекста.
     */
    private String getCurrentUsername() {
        try {
            User user = userService.getCurrentUser();
            return user != null ? user.getUsername() : "anonymous";
        } catch (Exception e) {
            logger.debug("Не удалось получить имя текущего пользователя: {}", e.getMessage());
            return "anonymous";
        }
    }
}