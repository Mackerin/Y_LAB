package com.marketplace.controller;

import com.marketplace.domain.model.Product;
import com.marketplace.domain.service.ProductService;
import com.marketplace.domain.service.UserService;
import com.marketplace.dto.CreateProductRequestDto;
import com.marketplace.dto.ProductDto;
import com.marketplace.exceptions.EntityNotFoundException;
import com.marketplace.exceptions.ValidationException;
import com.marketplace.mapper.CreateProductMapper;
import com.marketplace.mapper.ProductMapper;
import io.swagger.annotations.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.math.BigDecimal;
import java.util.List;

/**
 * Контроллер для управления товарами. Предоставляет REST API для операций CRUD, поиска и фильтрации товаров.
 */
@RestController
@RequestMapping("/api/products")
@Api(value = "Товары", tags = "Товары", description = "Операции с товарами (изменения доступны только админу)")
public class ProductController {
    private final ProductService productService;
    private final ProductMapper productMapper;
    private final UserService userService;
    private final CreateProductMapper createProductMapper;

    /**
     * Конструктор контроллера товаров с внедрением зависимостей через Spring. Инициализирует сервисы и мапперы для
     * преобразования DTO.
     *
     * @param productService      сервис для выполнения бизнес-логики над товарами
     * @param productMapper       маппер для преобразования между {@link Product} и {@link ProductDto} (в ответах)
     * @param createProductMapper маппер для преобразования {@link CreateProductRequestDto} в {@link Product} (создание)
     * @param userService         сервис для проверки прав доступа
     */
    @Autowired
    public ProductController(ProductService productService, ProductMapper productMapper,
                             CreateProductMapper createProductMapper, UserService userService) {
        this.productService = productService;
        this.productMapper = productMapper;
        this.createProductMapper = createProductMapper;
        this.userService = userService;
    }

    /**
     * Загружает все товары из сервиса и преобразует в DTO. Не требует аутентификации. Не содержит фильтрации или
     * пагинации.
     *
     * @return список всех товаров в виде {@link ProductDto}
     */
    @GetMapping
    @ApiOperation(
            value = "Получить все товары",
            notes = "Возвращает полный список товаров"
    )
    @ApiResponses({
            @ApiResponse(code = 200, message = "Список товаров успешно получен"),
            @ApiResponse(code = 500, message = "Внутренняя ошибка сервера")
    })
    public ResponseEntity<List<ProductDto>> getAllProducts() {
        List<Product> products = productService.getAllProducts();
        return ResponseEntity.ok(toProductDtos(products));
    }

    /**
     * Получает товар по ID через сервис. Выбрасывает {@link EntityNotFoundException}, если товар не найден.
     *
     * @param id идентификатор товара (обязательный, должен быть > 0)
     * @return найденный товар в виде {@link ProductDto}
     * @throws EntityNotFoundException если товар с указанным ID не существует
     */
    @GetMapping("/{id}")
    @ApiOperation(
            value = "Получить товар по ID",
            notes = "Возвращает информацию о товаре по его уникальному идентификатору"
    )
    @ApiResponses({
            @ApiResponse(code = 200, message = "Товар найден"),
            @ApiResponse(code = 404, message = "Товар не найден"),
            @ApiResponse(code = 500, message = "Внутренняя ошибка сервера")
    })
    public ResponseEntity<ProductDto> getProductById(
            @ApiParam(value = "Уникальный идентификатор товара", required = true, example = "1")
            @PathVariable("id") Long id) {
        Product product = productService.getProductById(id);
        return ResponseEntity.ok(productMapper.toDto(product));
    }

    /**
     * Создаёт новый товар в каталоге после проверки прав администратора. Входящие данные валидируются с помощью
     * аннотаций Bean Validation. Идентификатор товара генерируется автоматически при сохранении. После создания товар
     * повторно загружается из сервиса для формирования полного ответа.
     *
     * @param productDto DTO с данными нового товара (без идентификатора)
     * @return ответ с созданным товаром, включая сгенерированный ID и метаданные
     * @throws javax.validation.ConstraintViolationException если данные не прошли валидацию
     */
    @PostMapping
    @ApiOperation(
            value = "Создать новый товар",
            notes = "Добавляет новый товар в каталог. Доступно только админу"
    )
    @ApiResponses({
            @ApiResponse(code = 201, message = "Товар успешно создан"),
            @ApiResponse(code = 400, message = "Некорректные данные товара"),
            @ApiResponse(code = 403, message = "Доступ запрещён: требуется роль администратора"),
            @ApiResponse(code = 500, message = "Внутренняя ошибка сервера")
    })
    public ResponseEntity<ProductDto> createProduct(
            @ApiParam(value = "Данные нового товара", required = true)
            @RequestBody @Valid CreateProductRequestDto productDto) {

        if (!userService.isAdmin()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        Product product = createProductMapper.toEntity(productDto);
        Product savedProduct = productService.addProduct(product);
        return ResponseEntity.status(HttpStatus.CREATED).body(productMapper.toDto(savedProduct));
    }

    /**
     * Обновляет существующий товар с предварительной проверкой - пользователь должен быть администратором ID в пути и в
     * теле запроса должны совпадать
     *
     * @param id         ID товара из URL-пути
     * @param productDto обновлённые данные товара
     * @throws ValidationException     если ID не совпадают
     * @throws EntityNotFoundException если товар не найден
     */
    @PutMapping("/{id}")
    @ApiOperation(
            value = "Обновить существующий товар",
            notes = "Изменяет данные товара по его ID. Доступно только админу"
    )
    @ApiResponses({
            @ApiResponse(code = 200, message = "Товар успешно обновлён"),
            @ApiResponse(code = 400, message = "Некорректные данные или несовпадение ID"),
            @ApiResponse(code = 403, message = "Доступ запрещён: требуется роль администратора"),
            @ApiResponse(code = 404, message = "Товар не найден"),
            @ApiResponse(code = 500, message = "Внутренняя ошибка сервера")
    })
    public ResponseEntity<ProductDto> updateProduct(
            @ApiParam(value = "Идентификатор товара", required = true, example = "1")
            @PathVariable("id") Long id,
            @ApiParam(value = "Обновлённые данные товара", required = true)
            @RequestBody @Valid ProductDto productDto) {

        if (!userService.isAdmin()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(null);
        }

        validateIdsMatch(id, productDto.getId());
        Product product = productMapper.toEntity(productDto);
        product.setId(id);
        productService.updateProduct(product);
        Product updatedProduct = productService.getProductById(id);
        return ResponseEntity.ok(productMapper.toDto(updatedProduct));
    }

    /**
     * Удаляет товар по ID. Требует прав администратора. Не возвращает тело ответа.
     *
     * @param id идентификатор удаляемого товара
     * @throws EntityNotFoundException если товар не существует
     */
    @DeleteMapping("/{id}")
    @ApiOperation(
            value = "Удалить товар",
            notes = "Удаляет товар из каталога по его ID. Доступно только админу"
    )
    @ApiResponses({
            @ApiResponse(code = 204, message = "Товар успешно удалён"),
            @ApiResponse(code = 403, message = "Доступ запрещён: требуется роль администратора"),
            @ApiResponse(code = 404, message = "Товар не найден"),
            @ApiResponse(code = 500, message = "Внутренняя ошибка сервера")
    })
    public ResponseEntity<Void> deleteProduct(
            @ApiParam(value = "Идентификатор удаляемого товара", required = true, example = "1")
            @PathVariable("id") Long id) {

        if (!userService.isAdmin()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .build();
        }

        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Выполняет текстовый поиск товаров по ключевому слову. Поиск осуществляется по полям name и description
     * (регистронезависимо). Не требует аутентификации.
     *
     * @param keyword строка для поиска (не должна быть null или пустой)
     * @return список товаров, содержащих ключевое слово в названии или описании
     */
    @GetMapping("/search")
    @ApiOperation(
            value = "Поиск товаров по ключевому слову",
            notes = "Выполняет поиск по названию и описанию"
    )
    @ApiResponses({
            @ApiResponse(code = 200, message = "Результаты поиска получены"),
            @ApiResponse(code = 500, message = "Внутренняя ошибка сервера")
    })
    public ResponseEntity<List<ProductDto>> searchProducts(
            @ApiParam(value = "Ключевое слово для поиска", required = true, example = "смартфон")
            @RequestParam("keyword") String keyword) {
        List<Product> products = productService.searchProducts(keyword);
        return ResponseEntity.ok(toProductDtos(products));
    }

    /**
     * Возвращает все товары, у которых поле brand совпадает с заданным значением. Сравнение выполняется с учётом
     * регистра.
     *
     * @param brand название бренда (не пустое)
     * @return список товаров указанного бренда
     */
    @GetMapping("/filter/brand")
    @ApiOperation(
            value = "Фильтрация по бренду",
            notes = "Возвращает товары указанного бренда"
    )
    @ApiResponses({
            @ApiResponse(code = 200, message = "Товары по бренду получены"),
            @ApiResponse(code = 500, message = "Внутренняя ошибка сервера")
    })
    public ResponseEntity<List<ProductDto>> filterByBrand(
            @ApiParam(value = "Название бренда", required = true, example = "Samsung")
            @RequestParam("brand") String brand) {
        List<Product> products = productService.findByBrand(brand);
        return ResponseEntity.ok(toProductDtos(products));
    }

    /**
     * Возвращает товары, принадлежащие указанной категории. Категория должна существовать в системе, иначе - пустой
     * список.
     *
     * @param categoryId идентификатор категории ( > 0)
     * @return список товаров в заданной категории
     */
    @GetMapping("/filter/category")
    @ApiOperation(
            value = "Фильтрация по категории",
            notes = "Возвращает товары указанной категории"
    )
    @ApiResponses({
            @ApiResponse(code = 200, message = "Товары по категории получены"),
            @ApiResponse(code = 500, message = "Внутренняя ошибка сервера")
    })
    public ResponseEntity<List<ProductDto>> filterByCategory(
            @ApiParam(value = "ID категории", required = true, example = "2")
            @RequestParam("categoryId") Long categoryId) {
        List<Product> products = productService.findByCategoryId(categoryId);
        return ResponseEntity.ok(toProductDtos(products));
    }

    /**
     * Фильтрует товары по ценовому диапазону. Выбрасывает {@link IllegalArgumentException}, если minPrice > maxPrice или
     * значения отрицательны.
     *
     * @param minPrice минимальная допустимая цена (>= 0)
     * @param maxPrice максимальная допустимая цена (>= minPrice)
     * @return список товаров в указанном ценовом диапазоне
     * @throws IllegalArgumentException при некорректном диапазоне
     */
    @GetMapping("/filter/price")
    @ApiOperation(
            value = "Фильтрация по ценовому диапазону",
            notes = "Возвращает товары в указанном диапазоне цен"
    )
    @ApiResponses({
            @ApiResponse(code = 200, message = "Товары по цене получены"),
            @ApiResponse(code = 400, message = "Некорректный диапазон цен"),
            @ApiResponse(code = 500, message = "Внутренняя ошибка сервера")
    })
    public ResponseEntity<List<ProductDto>> filterByPriceRange(
            @ApiParam(value = "Минимальная цена", required = true, example = "100.00")
            @RequestParam("minPrice") BigDecimal minPrice,
            @ApiParam(value = "Максимальная цена", required = true, example = "1000.00")
            @RequestParam("maxPrice") BigDecimal maxPrice) {
        List<Product> products = productService.findByPriceRange(minPrice, maxPrice);
        return ResponseEntity.ok(toProductDtos(products));
    }

    /**
     * Преобразует список продуктов в список DTO. Устраняет дублирование кода маппинга.
     */
    private List<ProductDto> toProductDtos(List<Product> products) {
        return products.stream()
                .map(productMapper::toDto)
                .toList();
    }

    /**
     * Проверяет соответствие ID в пути и теле запроса.
     */
    private void validateIdsMatch(Long pathId, Long bodyId) {
        if (bodyId != null && !bodyId.equals(pathId)) {
            throw new ValidationException("ID в пути и в теле запроса не совпадают");
        }
    }
}