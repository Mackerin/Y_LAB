package com.marketplace.adapter.in.command;

import static com.marketplace.constants.ConsoleMessagesConstants.*;

/**
 * Команда для завершения работы приложения.
 */
public class ExitCommand implements MenuCommand {

    private final Runnable setRunningFalse;

    /**
     * Конструктор команды.
     *
     * @param setRunningFalse действие, которое устанавливает флаг running = false
     */
    public ExitCommand(Runnable setRunningFalse) {
        this.setRunningFalse = setRunningFalse;
    }

    /**
     * Выполняет завершение работы,
     * выводит прощальное сообщение и останавливает цикл меню.
     */
    @Override
    public void execute() {
        System.out.println(EXIT_MESSAGE);
        setRunningFalse.run();
        System.out.println(GOODBYE);
    }
}