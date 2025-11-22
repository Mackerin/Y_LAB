package com.marketplace.context;

import com.marketplace.adapter.out.JdbcAuditRepository;
import com.marketplace.adapter.out.JdbcProductRepository;
import com.marketplace.adapter.out.JdbcUserRepository;
import com.marketplace.application.port.in.AuditUseCase;
import com.marketplace.application.port.in.ProductUseCase;
import com.marketplace.application.port.in.UserUseCase;
import com.marketplace.aspect.LoggingAspect;
import com.marketplace.domain.service.AuditService;
import com.marketplace.domain.service.ProductService;
import com.marketplace.domain.service.UserService;
import com.marketplace.repository.rowmappers.AuditLogRowMapper;
import com.marketplace.repository.rowmappers.ProductRowMapper;
import com.marketplace.repository.rowmappers.UserRowMapper;

/**
 * Синглтон-холдер для инициализации аспекта LoggingAspect.
 */
public final class ApplicationAspectHolder {

    public static final ProductUseCase PRODUCT_SERVICE;
    public static final UserUseCase USER_SERVICE;
    public static final AuditUseCase AUDIT_SERVICE;
    public static final LoggingAspect LOGGING_ASPECT;

    /**
     * Статический блок инициализации. Создает и настраивает все необходимые зависимости приложения:
     * - Репозитории для доступа к данным;
     * - Сервисы для бизнес-логики;
     * - Аспекты для сквозной функциональности.
     */
    static {
        var productRepo = new JdbcProductRepository(ProductRowMapper.INSTANCE);
        var userRepo = new JdbcUserRepository(UserRowMapper.INSTANCE);
        var auditRepo = new JdbcAuditRepository(AuditLogRowMapper.INSTANCE);

        PRODUCT_SERVICE = new ProductService(productRepo);
        USER_SERVICE = new UserService(userRepo);
        AUDIT_SERVICE = new AuditService(auditRepo);

        LOGGING_ASPECT = new LoggingAspect();
        LOGGING_ASPECT.setAuditUseCase(AUDIT_SERVICE);
    }

    /**
     * Приватный конструктор для предотвращения создания экземпляров класса. Выбрасывает исключение при попытке создания
     * экземпляра утилитного класса.
     *
     * @throws UnsupportedOperationException при любой попытке создать экземпляр класса
     */
    private ApplicationAspectHolder() {
        throw new UnsupportedOperationException("Utility class");
    }
}