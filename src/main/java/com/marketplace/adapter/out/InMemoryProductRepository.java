package com.marketplace.adapter.out;

import com.marketplace.application.port.out.ProductRepository;
import com.marketplace.domain.model.Product;
import com.marketplace.domain.model.Category;

import java.util.*;
import java.util.stream.Collectors;

/**
 * In-memory реализация репозитория товаров.
 * Хранит товары в HashMap для быстрого доступа по ID.
 */
public class InMemoryProductRepository implements ProductRepository {
    private final Map<Long, Product> products = new HashMap<>();
    private Long nextId = 1L;

    /**
     * Загружает товары из внешнего источника.
     *
     * @param products список товаров для загрузки
     */
    public void loadProducts(List<Product> products) {
        this.products.clear();
        for (Product product : products) {
            if (product.getId() != null) {
                this.products.put(product.getId(), product);
                if (product.getId() >= nextId) {
                    nextId = product.getId() + 1;
                }
            }
        }
    }

    /**
     * Возвращает все товары для сохранения.
     *
     * @return список всех товаров
     */
    public List<Product> getAllProductsForPersistence() {
        return new ArrayList<>(products.values());
    }

    /**
     * Сохраняет товар (добавляет новый или обновляет существующий).
     *
     * @param product товар для сохранения
     * @return сохранённый товар
     */
    @Override
    public Product save(Product product) {
        if (product.getId() == null) {
            product.setId(nextId++);
        }
        products.put(product.getId(), product);
        return product;
    }

    /**
     * Находит товар по ID.
     *
     * @param id идентификатор товара
     * @return Optional с товаром или пустой Optional
     */
    @Override
    public Optional<Product> findById(Long id) {
        return Optional.ofNullable(products.get(id));
    }

    /**
     * Возвращает все товары.
     *
     * @return список всех товаров
     */
    @Override
    public List<Product> findAll() {
        return new ArrayList<>(products.values());
    }

    /**
     * Удаляет товар по ID.
     *
     * @param id идентификатор товара
     * @return true, если товар был удалён
     */
    @Override
    public boolean deleteById(Long id) {
        return products.remove(id) != null;
    }

    /**
     * Ищет товары по части названия.
     *
     * @param name часть названия
     * @return список найденных товаров
     */
    @Override
    public List<Product> findByName(String name) {
        if (name == null || name.trim().isEmpty()) {
            return new ArrayList<>();
        }
        String lowerName = name.trim().toLowerCase();
        return products.values().stream()
                .filter(product -> product.getName() != null &&
                        product.getName().toLowerCase().contains(lowerName))
                .collect(Collectors.toList());
    }

    /**
     * Находит товары по бренду.
     *
     * @param brand бренд
     * @return список найденных товаров
     */
    @Override
    public List<Product> findByBrand(String brand) {
        if (brand == null || brand.trim().isEmpty()) {
            return new ArrayList<>();
        }
        String normalizedBrand = brand.trim();
        return products.values().stream()
                .filter(product -> normalizedBrand.equalsIgnoreCase(product.getBrand()))
                .collect(Collectors.toList());
    }

    /**
     * Находит товары по категории.
     *
     * @param category категория
     * @return список найденных товаров
     */
    @Override
    public List<Product> findByCategory(Category category) {
        if (category == null || category.getId() == null) {
            return new ArrayList<>();
        }
        return products.values().stream()
                .filter(product -> category.equals(product.getCategory()))
                .collect(Collectors.toList());
    }

    /**
     * Находит товары в заданном диапазоне цен.
     *
     * @param minPrice минимальная цена
     * @param maxPrice максимальная цена
     * @return список найденных товаров
     */
    @Override
    public List<Product> findByPriceRange(Double minPrice, Double maxPrice) {
        if (minPrice == null || maxPrice == null || minPrice > maxPrice) {
            return new ArrayList<>();
        }
        return products.values().stream()
                .filter(product -> {
                    Double price = product.getPrice();
                    return price != null && price >= minPrice && price <= maxPrice;
                })
                .collect(Collectors.toList());
    }
}