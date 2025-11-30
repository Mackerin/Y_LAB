package com.marketplace.config;

import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.env.PropertiesPropertySource;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.support.EncodedResource;
import org.springframework.core.io.support.PropertySourceFactory;
import org.springframework.lang.Nullable;

import java.util.Properties;

/**
 * Фабрика источников свойств для загрузки конфигурации из YAML-файлов в Spring-контекст. Позволяет использовать файл
 * application.yml.
 */
public class YamlPropertySourceFactory implements PropertySourceFactory {

    /**
     * Создаёт источник свойств ({@link PropertySource}) на основе YAML-ресурса. Парсит YAML-файл с помощью
     * {@link YamlPropertiesFactoryBean} и преобразует его в стандартный объект {@link Properties}, совместимый с
     * Spring Environment.
     *
     * @param name     имя источника свойств
     * @param resource закодированный ресурс (YAML-файл из classpath)
     * @return экземпляр {@link PropertiesPropertySource}, содержащий загруженные свойства
     * @throws IllegalArgumentException если не удаётся загрузить или распарсить YAML-файл
     */
    @Override
    public PropertySource<?> createPropertySource(@Nullable String name, EncodedResource resource) {
        YamlPropertiesFactoryBean factory = new YamlPropertiesFactoryBean();
        factory.setResources(resource.getResource());
        Properties properties = factory.getObject();
        assert properties != null;
        return new PropertiesPropertySource(resource.getResource().getFilename() != null
                ? resource.getResource().getFilename() : "yamlProperties", properties);
    }
}