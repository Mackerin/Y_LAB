package com.marketplace.mapper;

import com.marketplace.domain.model.Product;
import com.marketplace.domain.model.Category;
import com.marketplace.dto.ProductDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.factory.Mappers;

/**
 * Маппер для преобразования между DTO и доменной моделью товара. Обеспечивает двустороннее преобразование от
 * HTTP-представления к бизнес-объекту и обратно.
 */
@Mapper
public interface ProductMapper {

    ProductMapper INSTANCE = Mappers.getMapper(ProductMapper.class);

    /**
     * Преобразует DTO товара в доменную модель. Идентификатор категории из DTO используется для создания частичного
     * объекта {@link Category} с заполненным только ID.
     *
     * @param dto объект передачи данных с информацией о товаре
     * @return доменная модель товара, готовая к обработке в сервисном слое
     */
    @Mapping(target = "category", source = "categoryId", qualifiedByName = "mapCategoryIdToCategory")
    @Mapping(target = "withId", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Product toEntity(ProductDto dto);

    /**
     * Преобразует доменную модель товара в DTO для передачи клиенту через HTTP.
     *
     * @param product доменная модель товара
     * @return DTO, содержащий данные о товаре в формате, пригодном для сериализации в JSON
     */
    @Mapping(target = "categoryId", source = "category.id")
    ProductDto toDto(Product product);

    /**
     * Вспомогательный метод для преобразования идентификатора категории в объект категории. Создаёт минимальный объект
     * {@link Category} только с ID.
     *
     * @param categoryId идентификатор категории из DTO
     * @return объект категории с установленным ID или null, если ID отсутствует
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