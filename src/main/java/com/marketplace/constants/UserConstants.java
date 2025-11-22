package com.marketplace.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.experimental.UtilityClass;

/**
 * Константы, связанные с пользователями системы.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class UserConstants {
    public static final String ADMIN_ROLE = "ADMIN";
    public static final String USER_ROLE = "USER";
}