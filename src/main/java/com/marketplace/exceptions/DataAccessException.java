package com.marketplace.exceptions;

/**
 * Исключение, указывающее на ошибку при обращении к данным.
 */
public class DataAccessException extends RuntimeException {

    /**
     * Создаёт новое исключение с указанным сообщением об ошибке.
     *
     * @param message описание причины исключения
     */
    public DataAccessException(String message) {
        super(message);
    }

    /**
     * Создаёт новое исключение с указанным сообщением и первопричиной.
     *
     * @param message описание причины исключения
     * @param cause   исходное исключение
     */
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}