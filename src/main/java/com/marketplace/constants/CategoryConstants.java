package com.marketplace.constants;

import com.marketplace.domain.model.Category;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Константы, связанные с категориями товаров.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class CategoryConstants {
    public static final List<Category> AVAILABLE_CATEGORIES = List.of(
            new Category(1L, "Электроника", "Электронные устройства"),
            new Category(2L, "Книги", "Книги и журналы"),
            new Category(3L, "Одежда", "Одежда и аксессуары"),
            new Category(4L, "Дом", "Товары для дома и сада"),
            new Category(5L, "Спорт", "Спортивное оборудование")
    );
}