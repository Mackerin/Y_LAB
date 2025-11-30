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
 * DTO для создания нового товара. Поле id отсутствует, так как генерируется автоматически.
 */
@ApiModel(description = "Запрос на создание нового товара.")
public class CreateProductRequestDto {

    @ApiModelProperty(value = "Название товара", example = "Смартфон новый", required = true)
    @NotBlank(message = "Название товара не может быть пустым")
    private final String name;

    @ApiModelProperty(value = "Описание товара", example = "Хороший смартфон с камерой", required = false)
    private final String description;

    @ApiModelProperty(value = "Цена товара", example = "29999.99", required = true)
    @NotNull(message = "Цена товара обязательна")
    @DecimalMin(value = "0.0", inclusive = true, message = "Цена не может быть отрицательной")
    private final BigDecimal price;
    @ApiModelProperty(value = "Бренд товара", example = "Samsung", required = true)
    @NotBlank(message = "Бренд не может быть пустым")
    private final String brand;

    @ApiModelProperty(value = "Идентификатор категории", example = "2", required = true)
    @NotNull(message = "Идентификатор категории обязателен")
    private final Long categoryId;

    @ApiModelProperty(value = "Количество на складе", example = "50", required = true)
    @NotNull(message = "Количество на складе обязательно")
    @Min(value = 0, message = "Количество на складе не может быть отрицательным")
    private final Integer stockQuantity;

    /**
     * Конструктор для десериализации JSON через Jackson.
     *
     * @param name          название товара
     * @param description   описание товара
     * @param price         цена товара ( >= 0)
     * @param brand         бренд товара
     * @param categoryId    идентификатор категории
     * @param stockQuantity количество товара на складе ( >= 0)
     */
    @JsonCreator
    public CreateProductRequestDto(
            @JsonProperty("name") String name,
            @JsonProperty("description") String description,
            @JsonProperty("price") BigDecimal price,
            @JsonProperty("brand") String brand,
            @JsonProperty("categoryId") Long categoryId,
            @JsonProperty("stockQuantity") Integer stockQuantity) {
        this.name = name;
        this.description = description;
        this.price = price;
        this.brand = brand;
        this.categoryId = categoryId;
        this.stockQuantity = stockQuantity;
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
     * @return описание товара или null, если не указано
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
     * Возвращает идентификатор категории, к которой относится товар.
     *
     * @return ID категории
     */
    public Long getCategoryId() {
        return categoryId;
    }

    /**
     * Возвращает количество единиц товара, доступных на складе.
     *
     * @return количество на складе
     */
    public Integer getStockQuantity() {
        return stockQuantity;
    }
}