package com.marketplace.adapter.in.command;

import com.marketplace.application.port.in.AuditUseCase;
import com.marketplace.domain.model.AuditLog;

import java.util.List;
import java.util.function.Consumer;

import static com.marketplace.constants.ConsoleMessagesConstants.*;

/**
 * Команда для отображения всех записей журнала аудита.
 */
public class ViewAuditLogsCommand implements MenuCommand {

    private final AuditUseCase auditUseCase;
    private final Consumer<List<AuditLog>> displayFunction;

    /**
     * Конструктор команды.
     *
     * @param auditUseCase    use case для получения записей аудита
     * @param displayFunction функция отображения записей
     */
    public ViewAuditLogsCommand(AuditUseCase auditUseCase,
                                Consumer<List<AuditLog>> displayFunction) {
        this.auditUseCase = auditUseCase;
        this.displayFunction = displayFunction;
    }

    /**
     * Выполняет отображение журнала аудита,
     * получает все записи через use case и передаёт их в функцию вывода.
     */
    @Override
    public void execute() {
        System.out.println(AUDIT_LOGS_HEADER);
        List<AuditLog> logs = auditUseCase.getAuditLogs();
        displayFunction.accept(logs);
    }
}