package com.marketplace.exceptions;

/**
 * Исключение, возникающее при попытке обращения к сущности, которой не существует в системе.
 */
public class EntityNotFoundException extends RuntimeException {

    /**
     * Создаёт новое исключение с указанным сообщением об ошибке.
     *
     * @param message описание причины исключения
     */
    public EntityNotFoundException(String message) {
        super(message);
    }
}