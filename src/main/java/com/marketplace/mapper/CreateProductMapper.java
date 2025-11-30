package com.marketplace.mapper;

import com.marketplace.domain.model.Category;
import com.marketplace.domain.model.Product;
import com.marketplace.dto.CreateProductRequestDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

/**
 * Маппер для преобразования запроса на создание товара в доменную модель. Используется только при POST /api/products.
 */
@Mapper(componentModel = "spring")
public interface CreateProductMapper {

    /**
     * Преобразует DTO запроса на создание товара в доменную модель.
     *
     * @param request DTO с данными нового товара (без ID)
     * @return доменная модель {@link Product}, готовая к сохранению
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "category", source = "categoryId", qualifiedByName = "mapCategoryIdToCategory")
    @Mapping(target = "withId", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Product toEntity(CreateProductRequestDto request);

    /**
     * Вспомогательный метод для создания объекта категории только по ID.
     */
    @Named("mapCategoryIdToCategory")
    default Category mapCategoryIdToCategory(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        Category category = new Category();
        category.setId(categoryId);
        return category;
    }
}