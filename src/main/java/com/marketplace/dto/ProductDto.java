package com.marketplace.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * DTO для передачи данных о товаре. Используется для всех запросов (кроме создания), а также для ответов.
 */
@ApiModel(description = "Модель товара для передачи данных клиенту")
public class ProductDto {
    @ApiModelProperty(value = "Уникальный идентификатор товара", example = "1", required = false)
    private Long id;

    @ApiModelProperty(value = "Название товара", example = "Смартфон Apple", required = true)
    @NotBlank(message = "Название товара не может быть пустым")
    private String name;
    @ApiModelProperty(value = "Описание товара", example = "Производительный смартфон с камерой 50 Мп", required = false)
    private String description;

    @ApiModelProperty(value = "Цена товара", example = "29999.99", required = true)
    @NotNull(message = "Цена товара обязательна")
    @DecimalMin(value = "0.0", inclusive = true, message = "Цена не может быть отрицательной")
    private BigDecimal price;

    @ApiModelProperty(value = "Бренд товара", example = "Samsung", required = true)
    @NotBlank(message = "Бренд не может быть пустым")
    private String brand;

    @ApiModelProperty(value = "Идентификатор категории", example = "1", required = true)
    @NotNull(message = "Идентификатор категории обязателен")
    private Long categoryId;

    @ApiModelProperty(value = "Количество на складе", example = "50", required = true)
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