package com.marketplace.aspect;

import com.marketplace.annotation.Auditable;
import com.marketplace.annotation.LogExecutionTime;
import com.marketplace.application.port.in.AuditUseCase;
import com.marketplace.context.UserContext;
import com.marketplace.domain.model.User;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Аспект, реализующий две ключевые функции - автоматический аудит действий пользователей и логирование времени
 * выполнения методов. Для работы аспекта требуется передача экземпляра {@link AuditUseCase} через сеттер и установка
 * текущего пользователя в {@link UserContext} перед вызовом бизнес-метода.
 */
@Aspect
public class LoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(LoggingAspect.class);

    private AuditUseCase auditUseCase;

    /**
     * Устанавливает зависимость {@link AuditUseCase} для выполнения аудита. Вызывается один раз при старте приложения.
     *
     * @param auditUseCase use case для аудита
     */
    public void setAuditUseCase(AuditUseCase auditUseCase) {
        this.auditUseCase = auditUseCase;
    }

    /**
     * Аспект аудита - перехватывает методы, помеченные аннотацией {@link Auditable}, и записывает событие в журнал
     * аудита от имени текущего пользователя.
     *
     * @param joinPoint точка соединения
     * @param auditable аннотация с метаданными действия
     * @return результат выполнения оригинального метода
     * @throws Throwable если метод выбросил исключение
     */
    @Around("@annotation(auditable)")
    public Object audit(ProceedingJoinPoint joinPoint, Auditable auditable) throws Throwable {
        User user = UserContext.getCurrentUser();
        Long entityId = extractEntityId(joinPoint);

        try {
            Object result = joinPoint.proceed();

            if (user != null && auditUseCase != null) {
                if ("User".equals(auditable.entityType())) {
                    if ("ВХОД".equals(auditable.action())) {
                        auditUseCase.logLogin(user.getId(), user.getUsername());
                    } else if ("ВЫХОД".equals(auditable.action())) {
                        auditUseCase.logLogout(user.getId(), user.getUsername());
                    }
                } else if ("Product".equals(auditable.entityType())) {
                    auditUseCase.logProductAction(
                            user.getId(),
                            user.getUsername(),
                            auditable.action(),
                            "Действие: " + auditable.action(),
                            entityId
                    );
                }
            }
            return result;
        } catch (Throwable t) {
            log.warn("Неудачная операция: {} у пользователя {}", auditable.action(), user != null ? user.getUsername()
                    : "аноним", t);
            throw t;
        }
    }

    /**
     * Аспект замера времени выполнения - перехватывает методы с аннотацией {@link LogExecutionTime} и записывает их
     * продолжительность в лог.
     *
     * @param joinPoint        точка соединения
     * @param logExecutionTime аннотация
     * @return результат выполнения метода
     * @throws Throwable если метод выбросил исключение
     */
    @Around("@annotation(logExecutionTime)")
    public Object logExecutionTime(ProceedingJoinPoint joinPoint, LogExecutionTime logExecutionTime) throws Throwable {
        long start = System.currentTimeMillis();
        try {
            Object result = joinPoint.proceed();
            long duration = System.currentTimeMillis() - start;
            log.info("Метод {} выполнился за {} мс", joinPoint.getSignature(), duration);
            return result;
        } catch (Throwable t) {
            long duration = System.currentTimeMillis() - start;
            log.error("Метод {} завершился с ошибкой за {} мс", joinPoint.getSignature(), duration, t);
            throw t;
        }
    }

    /**
     * Извлекает идентификатор сущности из аргументов метода.
     *
     * @param joinPoint точка соединения
     * @return ID сущности или null, если не удалось извлечь
     */
    private Long extractEntityId(ProceedingJoinPoint joinPoint) {
        Object[] args = joinPoint.getArgs();
        if (args != null && args.length > 0) {
            Object firstArg = args[0];
            if (firstArg != null) {
                try {
                    java.lang.reflect.Method getIdMethod = firstArg.getClass().getMethod("getId");
                    Object id = getIdMethod.invoke(firstArg);
                    return id instanceof Long ? (Long) id : null;
                } catch (Exception e) {
                    log.debug("Не удалось извлечь entityId из аргумента", e);
                }
            }
        }
        return null;
    }
}