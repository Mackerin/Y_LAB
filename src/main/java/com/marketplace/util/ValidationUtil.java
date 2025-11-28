package com.marketplace.util;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import java.util.Set;

/**
 * Утилитный класс для централизованной валидации объектов с использованием Jakarta Bean Validation. Предоставляет
 * статический экземпляр {@link Validator}, который можно использовать в любом слое приложения для проверки корректности
 * DTO перед обработкой бизнес-логики.
 */
public final class ValidationUtil {

    public static final Validator VALIDATOR;

    static {
        ValidatorFactory factory;
        try {
            factory = Validation.buildDefaultValidatorFactory();
        } catch (Exception e) {
            throw new ExceptionInInitializerError("Не удалось инициализировать Jakarta Bean Validation: " +
                    e.getMessage());
        }
        VALIDATOR = factory.getValidator();
    }

    /**
     * Закрытый конструктор для предотвращения создания экземпляров класса.
     */
    private ValidationUtil() {
    }

    /**
     * Проверяет валидность указанного объекта в соответствии с аннотациями Jakarta Bean Validation. Метод возвращает
     * множество нарушений ограничений. Если множество пусто - объект валиден.
     *
     * @param <T>    тип проверяемого объекта
     * @param object объект для валидации
     * @return множество нарушений или пусто, если объект валиден
     * @throws IllegalArgumentException если передан null
     */
    public static <T> Set<ConstraintViolation<T>> validate(T object) {
        if (object == null) {
            throw new IllegalArgumentException("Объект для валидации не может быть null");
        }
        return VALIDATOR.validate(object);
    }

    /**
     * Проверяет, является ли указанный объект валидным.
     *
     * @param <T>    тип проверяемого объекта
     * @param object объект для валидации
     * @return true, если объект валиден и false в противном случае
     * @throws IllegalArgumentException если передан null
     */
    public static <T> boolean isValid(T object) {
        return validate(object).isEmpty();
    }
}