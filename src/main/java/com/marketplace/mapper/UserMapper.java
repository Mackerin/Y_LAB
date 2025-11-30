package com.marketplace.mapper;

import com.marketplace.domain.model.User;
import com.marketplace.dto.UserDto;
import org.mapstruct.Mapper;

/**
 * Маппер для преобразования между DTO и доменной моделью пользователя. Используется при возврате информации о
 * пользователе в HTTP-ответах.
 */
@Mapper(componentModel = "spring")
public interface UserMapper {

    /**
     * Преобразует доменную модель пользователя в DTO. Применяется при сериализации данных пользователя для отправки
     * клиенту.
     *
     * @param user доменная модель пользователя
     * @return DTO, содержащий публичные данные о пользователе
     */
    UserDto toDto(User user);
}