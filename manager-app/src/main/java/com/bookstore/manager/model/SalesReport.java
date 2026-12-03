package com.bookstore.manager.model;

import java.util.List;

public record SalesReport(String from, String to, int orderCount, double revenue, List<Order> orders,
                          List<BestSeller> bestSellers) {

    public record BestSeller(String bookId, String title, String author, int copiesBought, int copiesRented) {

        public int total() {
            return copiesBought + copiesRented;
        }
    }
}
