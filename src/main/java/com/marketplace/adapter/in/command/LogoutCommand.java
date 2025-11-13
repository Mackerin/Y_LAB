package com.marketplace.adapter.in.command;

import com.marketplace.application.port.in.UserUseCase;
import com.marketplace.application.port.in.AuditUseCase;

import static com.marketplace.constants.ConsoleMessagesConstants.*;

/**
 * Команда для выхода текущего пользователя из системы.
 */
public class LogoutCommand implements MenuCommand {

    private final UserUseCase userUseCase;
    private final AuditUseCase auditUseCase;

    /**
     * Конструктор команды.
     *
     * @param userUseCase  use case для управления сессией пользователя
     * @param auditUseCase use case для записи события выхода
     */
    public LogoutCommand(UserUseCase userUseCase, AuditUseCase auditUseCase) {
        this.userUseCase = userUseCase;
        this.auditUseCase = auditUseCase;
    }

    /**
     * Выполняет выход пользователя:
     * завершает текущую сессию, записывает событие в журнал аудита
     * и выводит сообщение об успешном выходе.
     */
    @Override
    public void execute() {
        String username = userUseCase.getCurrentUsername();
        userUseCase.logout();
        auditUseCase.logLogout(username);
        System.out.println(LOGOUT_SUCCESS);
    }
}