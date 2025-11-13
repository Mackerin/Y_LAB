package com.marketplace.adapter.in.command;

/**
 * Интерфейс команды консольного меню.
 * Инкапсулирует действие, выполняемое при выборе пункта меню.
 */
@FunctionalInterface
public interface MenuCommand {
    /**
     * Выполняет действие, связанное с командой.
     */
    void execute();
}