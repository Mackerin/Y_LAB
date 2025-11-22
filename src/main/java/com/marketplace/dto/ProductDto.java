package com.marketplace.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/**
 * DTO для передачи данных о товаре. Используется для запросов на создание и обновление товаров, а также для ответов.
 */
public class ProductDto {

    private Long id;

    @NotBlank(message = "Название товара не может быть пустым")
    private String name;

    private String description;

    @NotNull(message = "Цена товара обязательна")
    @DecimalMin(value = "0.0", inclusive = true, message = "Цена не может быть отрицательной")
    private BigDecimal price;

    @NotBlank(message = "Бренд не может быть пустым")
    private String brand;

    @NotNull(message = "Идентификатор категории обязателен")
    private Long categoryId;

    @NotNull(message = "Количество на складе обязательно")
    @Min(value = 0, message = "Количество на складе не может быть отрицательным")
    private Integer stockQuantity;

    /**
     * Конструктор для десериализации JSON с использованием Jackson.
     *
     * @param id            идентификатор товара
     * @param name          название товара
     * @param description   описание товара
     * @param price         цена товара
     * @param brand         бренд товара
     * @param categoryId    идентификатор категории
     * @param stockQuantity количество на складе
     */
    @JsonCreator
    public ProductDto(
            @JsonProperty("id") Long id,
            @JsonProperty("name") String name,
            @JsonProperty("description") String description,
            @JsonProperty("price") BigDecimal price,
            @JsonProperty("brand") String brand,
            @JsonProperty("categoryId") Long categoryId,
            @JsonProperty("stockQuantity") Integer stockQuantity) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
        this.brand = brand;
        this.categoryId = categoryId;
        this.stockQuantity = stockQuantity;
    }

    /**
     * Возвращает идентификатор товара.
     *
     * @return идентификатор товара или null, если товар новый
     */
    public Long getId() {
        return id;
    }

    /**
     * Возвращает название товара.
     *
     * @return название товара
     */
    public String getName() {
        return name;
    }

    /**
     * Возвращает описание товара.
     *
     * @return описание товара или null
     */
    public String getDescription() {
        return description;
    }

    /**
     * Возвращает цену товара.
     *
     * @return цена товара
     */
    public BigDecimal getPrice() {
        return price;
    }

    /**
     * Возвращает бренд товара.
     *
     * @return бренд товара
     */
    public String getBrand() {
        return brand;
    }

    /**
     * Возвращает идентификатор категории товара.
     *
     * @return идентификатор категории
     */
    public Long getCategoryId() {
        return categoryId;
    }

    /**
     * Возвращает количество товара на складе.
     *
     * @return количество на складе
     */
    public Integer getStockQuantity() {
        return stockQuantity;
    }
}