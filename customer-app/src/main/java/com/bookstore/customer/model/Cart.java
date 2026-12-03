package com.bookstore.customer.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public class Cart {

    public static final String BUY = "BUY";
    public static final String RENT = "RENT";
    //same rule as the order service, which decides the final price
    private static final BigDecimal RENTAL_RATE = new BigDecimal("0.30");

    public record Line(Book book, String type, int quantity) {

        public double unitPrice() {
            return type.equals(RENT) ? rentPrice(book) : book.price();
        }

        public double lineTotal() {
            return BigDecimal.valueOf(unitPrice()).multiply(BigDecimal.valueOf(quantity)).doubleValue();
        }
    }

    private final ObservableList<Line> lines = FXCollections.observableArrayList();

    public static double rentPrice(Book book) {
        return BigDecimal.valueOf(book.price()).multiply(RENTAL_RATE).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    public ObservableList<Line> lines() {
        return lines;
    }

    public void add(Book book, String type, int quantity) {
        for (int i = 0; i < lines.size(); i++) {
            Line line = lines.get(i);
            if (line.book().id().equals(book.id()) && line.type().equals(type)) {
                lines.set(i, new Line(book, type, line.quantity() + quantity));
                return;
            }
        }
        lines.add(new Line(book, type, quantity));
    }

    //bought and rented copies together
    public int quantityOf(Book book) {
        return lines.stream().filter(l -> l.book().id().equals(book.id())).mapToInt(Line::quantity).sum();
    }

    public double total() {
        return lines.stream().map(l -> BigDecimal.valueOf(l.lineTotal()))
                .reduce(BigDecimal.ZERO, BigDecimal::add).doubleValue();
    }

    public boolean isEmpty() {
        return lines.isEmpty();
    }

    public void clear() {
        lines.clear();
    }

    //the body for POST /api/orders
    public Map<String, Object> toRequest() {
        List<Map<String, Object>> items = lines.stream()
                .map(l -> Map.<String, Object>of("bookId", l.book().id(), "quantity", l.quantity(), "type", l.type()))
                .toList();
        return Map.of("items", items);
    }
}
