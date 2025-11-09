package com.marketplace.domain.model;

import lombok.*;

/**
 * Доменная сущность, представляющая категорию товаров.
 * Используется для логической группировки товаров в каталоге.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
@EqualsAndHashCode
public class Category {
    private Long id;
    private String name;
    private String description;
}