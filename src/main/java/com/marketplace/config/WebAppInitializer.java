package com.marketplace.config;

import org.springframework.web.servlet.support.AbstractAnnotationConfigDispatcherServletInitializer;

/**
 * Инициализатор веб-приложения для запуска Spring MVC без web.xml. Наследуется от
 * {@link AbstractAnnotationConfigDispatcherServletInitializer}, что позволяет разделить конфигурацию на два контекста:
 * - Корневой контекст для сервисов, репозиториев, БД, AOP (управляется через {@link AppConfig});
 * - Веб контекст - для контроллеров, обработки HTTP-запросов (управляется через {@link WebConfig})
 */
public class WebAppInitializer extends AbstractAnnotationConfigDispatcherServletInitializer {

    /**
     * Указывает классы конфигурации для корневого контекста Spring. В корневом контексте регистрируются компоненты, не
     * зависящие от веб-слоя - сервисы, репозитории, источники данных, аспекты, кэши.
     *
     * @return массив классов конфигурации корневого контекста
     */
    @Override
    protected Class<?>[] getRootConfigClasses() {
        return new Class<?>[]{AppConfig.class};
    }

    /**
     * Указывает классы конфигурации для web контекста Spring. В нем регистрируются компоненты, связанные с обработкой
     * HTTP - контроллеры, конвертеры сообщений, настройки MVC, Swagger.
     *
     * @return массив классов конфигурации веб-контекста
     */
    @Override
    protected Class<?>[] getServletConfigClasses() {
        return new Class<?>[]{WebConfig.class};
    }

    /**
     * Определяет URL-паттерны, по которым будет перехватываться трафик для обработки DispatcherServlet'ом.
     * "/" означает, что все запросы будут обрабатываться Spring MVC.
     *
     * @return массив строковых паттернов сопоставления сервлета
     */
    @Override
    protected String[] getServletMappings() {
        return new String[]{"/"};
    }
}