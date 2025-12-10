package com.marketplace.exceptions;

/**
 * Исключение, выбрасываемое при ошибках валидации данных. Используется для случаев невалидных входных данных, нарушений
 * бизнес-правил.
 */
public class ValidationException extends RuntimeException {

    /**
     * Создает новое исключение валидации с указанным сообщением.
     *
     * @param message детальное сообщение об ошибке валидации
     */
    public ValidationException(String message) {
        super(message);
    }

    /**
     * Создает новое исключение валидации с указанным сообщением и причиной.
     *
     * @param message детальное сообщение об ошибке валидации
     * @param cause исходное исключение
     */
    public ValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}