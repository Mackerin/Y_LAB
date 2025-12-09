package com.marketplace.exceptions;

/**
 * Исключение, выбрасываемое при ошибках аутентификации. Используется для случаев неверных учетных данных, истекших
 * сессий и т.д.
 */
public class AuthenticationException extends RuntimeException {

    /**
     * Создает новое исключение аутентификации с указанным сообщением.
     *
     * @param message детальное сообщение об ошибке
     */
    public AuthenticationException(String message) {
        super(message);
    }

    /**
     * Создает новое исключение аутентификации с указанным сообщением и причиной.
     *
     * @param message детальное сообщение об ошибке
     * @param cause исходное исключение
     */
    public AuthenticationException(String message, Throwable cause) {
        super(message, cause);
    }
}