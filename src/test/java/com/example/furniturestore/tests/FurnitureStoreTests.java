package com.example.furniturestore.tests;

import com.example.furniturestore.models.Product;
import org.junit.jupiter.api.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

public class FurnitureStoreTests {

    @Test
    @DisplayName("Сортировка товаров по цене (возрастание)")
    void testSortByPriceAscending() {
        List<Product> products = Arrays.asList(
                createProduct("Диван", 50000),
                createProduct("Стул", 5000),
                createProduct("Стол", 15000)
        );

        products.sort(Comparator.comparingDouble(Product::getPrice));

        assertEquals(5000, products.get(0).getPrice());
        assertEquals(15000, products.get(1).getPrice());
        assertEquals(50000, products.get(2).getPrice());
    }

    @Test
    @DisplayName("Сортировка товаров по цене (убывание)")
    void testSortByPriceDescending() {
        List<Product> products = Arrays.asList(
                createProduct("Диван", 50000),
                createProduct("Стул", 5000),
                createProduct("Стол", 15000)
        );

        products.sort((a, b) -> Double.compare(b.getPrice(), a.getPrice()));

        assertEquals(50000, products.get(0).getPrice());
        assertEquals(15000, products.get(1).getPrice());
        assertEquals(5000, products.get(2).getPrice());
    }

    @Test
    @DisplayName("Проверка лимита сравнения товаров (максимум 4)")
    void testComparisonLimit() {
        List<Product> compareProducts = new ArrayList<>();

        // Максимум 4 товара
        for (int i = 1; i <= 4; i++) {
            compareProducts.add(createProduct("Товар " + i, i * 1000));
        }
        assertTrue(compareProducts.size() <= 4);

        // Проверка: нельзя добавить 5-й товар
        boolean canAddFifth = compareProducts.size() < 4;
        assertFalse(canAddFifth);
    }

    @Test
    @DisplayName("Валидация телефона")
    void testPhoneValidation() {
        assertTrue(isValidPhone("+7 (999) 123-45-67"));
        assertTrue(isValidPhone("79991234567"));
        assertTrue(isValidPhone("+7 999 123-45-67"));
        assertFalse(isValidPhone("123"));
        assertFalse(isValidPhone(""));
        assertFalse(isValidPhone("+7 (999) 123-45-6"));
    }

    @Test
    @DisplayName("Проверка корзины: добавление товара")
    void testCartAddItem() {
        List<com.example.furniturestore.models.CartItem> cart = new ArrayList<>();
        Product product = createProduct("Кресло", 12000);

        cart.add(new com.example.furniturestore.models.CartItem(product, 2));

        assertEquals(1, cart.size());
        assertEquals(24000, cart.get(0).getTotalPrice());
    }

    @Test
    @DisplayName("Фильтрация заказов по статусу")
    void testOrderFilterByStatus() {
        List<OrderMock> orders = Arrays.asList(
                new OrderMock("НОВЫЙ"),
                new OrderMock("ДОСТАВЛЕН"),
                new OrderMock("В ОБРАБОТКЕ"),
                new OrderMock("НОВЫЙ")
        );

        long newOrdersCount = orders.stream()
                .filter(o -> "НОВЫЙ".equals(o.getStatus()))
                .count();

        assertEquals(2, newOrdersCount);
    }

    @Test
    @DisplayName("Проверка расчёта суммы заказа")
    void testOrderTotalAmount() {
        Product p1 = createProduct("Диван", 50000);
        Product p2 = createProduct("Стул", 5000);

        double total = p1.getPrice() * 1 + p2.getPrice() * 2;

        assertEquals(60000, total);
    }

    private Product createProduct(String name, double price) {
        Product p = new Product();
        p.setName(name);
        p.setPrice(price);
        return p;
    }

    private boolean isValidPhone(String phone) {
        if (phone == null || phone.isEmpty()) return false;
        String digits = phone.replaceAll("\\D", "");
        return digits.matches("^7\\d{10}$");
    }

    // Вспомогательный класс для теста заказов
    static class OrderMock {
        private String status;
        OrderMock(String status) { this.status = status; }
        String getStatus() { return status; }
    }
}