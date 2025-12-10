package com.marketplace.logging.aspect;

import com.marketplace.logging.annotation.LogExecutionTime;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Аспект для логирования времени выполнения методов и обработки исключений. Обеспечивает мониторинг производительности
 * и отладку приложения через перехват вызовов методов и запись информации в логи.
 */
@Aspect
@Component
public class LoggingAspect {

    private static final Logger logger = LoggerFactory.getLogger(LoggingAspect.class);

    /**
     * Логирует время выполнения методов, помеченных аннотацией {@link LogExecutionTime}. В случае успешного выполнения
     * выводит время выполнения, в случае ошибки - время до возникновения исключения и информацию об ошибке.
     *
     * @param joinPoint        точка соединения для перехватываемого метода
     * @param logExecutionTime аннотация логирования времени выполнения
     * @return результат выполнения исходного метода
     * @throws Throwable если исходный метод выбрасывает исключение
     */
    @Around("@annotation(logExecutionTime)")
    public Object logExecutionTime(ProceedingJoinPoint joinPoint, LogExecutionTime logExecutionTime) throws Throwable {
        long startTime = System.currentTimeMillis();
        String methodName = joinPoint.getSignature().getName();
        String className = joinPoint.getTarget().getClass().getSimpleName();

        logger.info("Начало выполнения метода: {}.{}", className, methodName);

        try {
            Object result = joinPoint.proceed();
            long executionTime = System.currentTimeMillis() - startTime;

            logger.info("✅ Метод {}.{} успешно выполнен за {} мс",
                    className, methodName, executionTime);
            return result;

        } catch (RuntimeException e) {
            long executionTime = System.currentTimeMillis() - startTime;
            logger.error("❌ Метод {}.{} завершился с ошибкой через {} мс: {}",
                    className, methodName, executionTime, e.getMessage());
            throw e;
        }
    }

    /**
     * Логирует исключения, возникшие при выполнении методов с аннотацией {@link LogExecutionTime}. Вызывается
     * автоматически после выброса исключения из перехватываемого метода.
     *
     * @param ex исключение, выброшенное из исходного метода
     */
    @AfterThrowing(
            pointcut = "@annotation(com.marketplace.logging.annotation.LogExecutionTime)",
            throwing = "ex"
    )
    public void logAnnotatedMethodException(Exception ex) {
        logger.error("Выполнение метода с аннотацией @LogExecutionTime завершилось исключением: {}", ex.getMessage(), ex);
    }

    /**
     * Логирует время выполнения всех методов в пакете сервисов. Дополнительно выявляет медленные методы.
     *
     * @param joinPoint точка соединения для перехватываемого сервисного метода
     * @return результат выполнения исходного сервисного метода
     * @throws Throwable если исходный метод выбрасывает исключение
     */
    @Around("execution(* com.marketplace.service.*.*(..))")
    public Object logServiceMethodExecution(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();
        String methodName = joinPoint.getSignature().getName();
        String className = joinPoint.getTarget().getClass().getSimpleName();

        try {
            Object result = joinPoint.proceed();
            long executionTime = System.currentTimeMillis() - startTime;

            if (executionTime > 1000) {
                logger.warn("Медленный метод: {}.{} выполнен за {} мс",
                        className, methodName, executionTime);
            }

            return result;

        } catch (RuntimeException e) {
            long executionTime = System.currentTimeMillis() - startTime;
            logger.error("Метод {}.{} завершился с ошибкой через {} мс: {}",
                    className, methodName, executionTime, e.getMessage());
            throw e;
        }
    }

    /**
     * Логирует исключения, возникшие при выполнении сервисных методов. Вызывается автоматически после выброса
     * исключения из любого сервисного метода.
     *
     * @param ex исключение, выброшенное из сервисного метода
     */
    @AfterThrowing(
            pointcut = "execution(* com.marketplace.service.*.*(..))",
            throwing = "ex"
    )
    public void logServiceException(Exception ex) {
        logger.error("Сервисный метод завершился исключением: {}", ex.getMessage(), ex);
    }

    /**
     * Логирует проверяемые исключения.
     */
    @AfterThrowing(
            pointcut = "@annotation(com.marketplace.logging.annotation.LogExecutionTime)",
            throwing = "ex"
    )
    public void logCheckedException(Exception ex) {
        if (!(ex instanceof RuntimeException)) {
            logger.error("Выполнение метода завершилось исключением: {}", ex.getMessage(), ex);
        }
    }
}