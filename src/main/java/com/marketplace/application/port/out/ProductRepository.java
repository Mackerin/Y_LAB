package com.marketplace.application.port.out;

import com.marketplace.domain.model.Category;
import com.marketplace.domain.model.Product;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Выходной порт для операций сохранения товаров.
 * Определяет контракт для доступа к данным товаров.
 */
public interface ProductRepository {

    /**
     * Сохраняет товар в хранилище.
     *
     * @param product товар для сохранения
     * @return сохранённый товар
     */
    Product save(Product product);

    /**
     * Находит товар по его идентификатору.
     *
     * @param id идентификатор товара
     * @return Optional с товаром, если найден
     */
    Optional<Product> findById(Long id);

    /**
     * Получает все товары из хранилища.
     *
     * @return список всех товаров
     */
    List<Product> findAll();

    /**
     * Удаляет товар по его идентификатору.
     *
     * @param id идентификатор товара для удаления
     * @return true, если удаление успешно
     */
    boolean deleteById(Long id);

    /**
     * Находит товары по названию, содержащему указанную строку.
     *
     * @param name имя для поиска
     * @return список подходящих товаров
     */
    List<Product> findByName(String name);

    /**
     * Находит товары по бренду.
     *
     * @param brand бренд для фильтрации
     * @return список товаров указанного бренда
     */
    List<Product> findByBrand(String brand);

    /**
     * Находит товары по категории.
     *
     * @param category категория для фильтрации
     * @return список товаров в указанной категории
     */
    List<Product> findByCategory(Category category);

    /**
     * Находит товары по идентификатору категории.
     *
     * @param categoryId идентификатор категории для фильтрации
     * @return список товаров в указанной категории и пустой список, если категория не найдена
     */
    List<Product> findByCategoryId(Long categoryId);

    /**
     * Находит товары в заданном ценовом диапазоне.
     *
     * @param minPrice минимальная цена
     * @param maxPrice максимальная цена
     * @return список товаров в ценовом диапазоне
     */
    List<Product> findByPriceRange(BigDecimal minPrice, BigDecimal maxPrice);

    /**
     * Выполняет поиск товаров по ключевому слову в названии, описании и бренде (регистронезависимо).
     *
     * @param keyword ключевое слово для поиска
     * @return список товаров, соответствующих запросу
     */
    List<Product> searchByKeyword(String keyword);

    /**
     * Возвращает общее количество продуктов в каталоге.
     *
     * @return количество продуктов
     */
    long count();
}