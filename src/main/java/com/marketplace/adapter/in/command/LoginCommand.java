package com.marketplace.adapter.in.command;

import com.marketplace.application.port.in.UserUseCase;
import com.marketplace.application.port.in.AuditUseCase;

import java.util.function.Function;

import static com.marketplace.constants.ConsoleMessagesConstants.*;

/**
 * Команда входа пользователя в систему.
 */
public class LoginCommand implements MenuCommand {

    private final UserUseCase userUseCase;
    private final AuditUseCase auditUseCase;
    private final Function<String, String> promptFunction;

    /**
     * Конструктор команды входа в систему с необходимыми зависимостями.
     *
     * @param userUseCase    use case для выполнения аутентификации и управления сессией
     * @param auditUseCase   use case для логирования событий безопасности
     * @param promptFunction функция для получения ввода от пользователя
     */
    public LoginCommand(UserUseCase userUseCase, AuditUseCase auditUseCase, Function<String, String> promptFunction) {
        this.userUseCase = userUseCase;
        this.auditUseCase = auditUseCase;
        this.promptFunction = promptFunction;
    }

    /**
     * Выполняет процесс входа пользователя - запрашивает логин и пароль и при успехе логирует событие входа и выводит
     * приветствие, при неудаче - сообщение об ошибке.
     */
    @Override
    public void execute() {
        String username = promptFunction.apply(PROMPT_USERNAME);
        String password = promptFunction.apply(PROMPT_PASSWORD);

        boolean success = userUseCase.login(username, password);
        if (success) {
            Long userId = userUseCase.getCurrentUserId();
            if (userId != null) {
                auditUseCase.logLogin(userId, username);
            }
            System.out.println(LOGIN_SUCCESS + username);
        } else {
            System.out.println(LOGIN_FAILURE);
        }
    }
}