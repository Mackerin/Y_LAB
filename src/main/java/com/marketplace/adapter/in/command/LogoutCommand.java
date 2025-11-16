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
     * Конструктор команды выхода из системы с необходимыми зависимостями.
     *
     * @param userUseCase  use case для управления сессией пользователя
     * @param auditUseCase use case для логирования событий аудита
     */
    public LogoutCommand(UserUseCase userUseCase, AuditUseCase auditUseCase) {
        this.userUseCase = userUseCase;
        this.auditUseCase = auditUseCase;
    }

    /**
     * Выполняет процесс выхода пользователя из системы.
     */
    @Override
    public void execute() {
        Long userId = userUseCase.getCurrentUserId();
        String username = userUseCase.getCurrentUsername();

        userUseCase.logout();

        if (userId != null && username != null) {
            auditUseCase.logLogout(userId, username);
        }

        System.out.println(LOGOUT_SUCCESS);
    }
}