package com.marketplace.domain.model;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Доменная сущность, представляющая товар в каталоге.
 * Содержит информацию о товаре, включая название, цену, бренд, категорию и данные о запасах.
 */
@Getter
@Setter
@NoArgsConstructor
public class Product {
    private Long id;
    private String name;
    private String description;
    private BigDecimal price;
    private String brand;
    private Category category;
    private Integer stockQuantity;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /**
     * Конструктор товара товар с указанными деталями.
     *
     * @param id            идентификатор товара
     * @param name          название товара
     * @param description   описание товара
     * @param price         цена товара
     * @param brand         бренд товара
     * @param category      категория товара
     * @param stockQuantity доступное количество на складе
     */
    public Product(Long id, String name, String description, BigDecimal price,
                   String brand, Category category, Integer stockQuantity) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
        this.brand = brand;
        this.category = category;
        this.stockQuantity = stockQuantity;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Создает копию товара с новым идентификатором. Используется в JDBC репозиториях при сохранении новых сущностей.
     *
     * @param newId новый идентификатор
     * @return копия товара с указанным ID
     */
    public Product withId(Long newId) {
        Product product = new Product();
        product.setId(newId);
        product.setName(this.name);
        product.setDescription(this.description);
        product.setPrice(this.price);
        product.setBrand(this.brand);
        product.setCategory(this.category);
        product.setStockQuantity(this.stockQuantity);
        product.setCreatedAt(this.createdAt);
        product.setUpdatedAt(this.updatedAt);
        return product;
    }

    /**
     * @return строковое представление товара
     */
    @Override
    public String toString() {
        return String.format("Товар{id=%d, название='%s', цена=%.2f, бренд='%s', категория=%s, остаток=%d}",
                id, name, price, brand, category != null ? category.getName() : "null", stockQuantity);
    }

    /**
     * Проверяет, равны ли два товара.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Product product = (Product) o;
        return java.util.Objects.equals(id, product.id);
    }

    /**
     * @return хэш-код на основе ID товара
     */
    @Override
    public int hashCode() {
        return java.util.Objects.hash(id);
    }
}