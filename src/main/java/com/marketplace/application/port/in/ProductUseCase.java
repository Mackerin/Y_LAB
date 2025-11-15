package com.marketplace.application.port.in;

import com.marketplace.domain.model.Product;
import com.marketplace.domain.model.Category;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Входной порт, определяющий варианты использования для управления товарами.
 * Этот интерфейс представляет контракт приложения для операций с товарами.
 */
public interface ProductUseCase {

    /**
     * Добавляет новый товар в каталог.
     *
     * @param product товар для добавления
     * @return сохранённый товар
     * @throws IllegalArgumentException если данные товара некорректны
     */
    Product addProduct(Product product);

    /**
     * Получает товар по его идентификатору.
     *
     * @param id идентификатор товара
     * @return товар, если найден
     * @throws IllegalArgumentException если товар не найден
     */
    Product getProductById(Long id);

    /**
     * Получает все товары в каталоге.
     *
     * @return список всех товаров
     */
    List<Product> getAllProducts();

    /**
     * Обновляет существующий товар.
     *
     * @param product товар с обновлённой информацией
     * @return true, если обновление успешно
     */
    boolean updateProduct(Product product);

    /**
     * Удаляет товар по его идентификатору.
     *
     * @param id идентификатор товара для удаления
     * @return true, если удаление успешно
     */
    boolean deleteProduct(Long id);

    /**
     * Выполняет поиск товаров по ключевому слову в названии, описании или бренде.
     *
     * @param keyword ключевое слово для поиска
     * @return список подходящих товаров
     */
    List<Product> searchProducts(String keyword);

    /**
     * Находит товары по названию бренда.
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
     * @param categoryId идентификатор категории
     * @return список товаров в указанной категории
     * @throws IllegalArgumentException если категория с указанным ID не существует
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
     * Получает общее количество товаров в каталоге.
     *
     * @return количество товаров
     */
    int getTotalProducts();

    /**
     * Получает все доступные категории товаров.
     *
     * @return список доступных категорий
     */
    List<Category> getAvailableCategories();

    /**
     * Получает комплексные метрики системы, включая производительность и статистику кэша.
     *
     * @return мапа, содержащая все системные метрики
     */
    Map<String, Object> getSystemMetrics();
}