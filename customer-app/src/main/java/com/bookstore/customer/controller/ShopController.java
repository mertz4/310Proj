package com.bookstore.customer.controller;

import java.util.List;

import com.bookstore.customer.App;
import com.bookstore.customer.model.Book;
import com.bookstore.customer.model.Cart;

import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

public class ShopController {

    private final App app;
    private final Cart cart = new Cart();
    private String lastKeyword = "";

    @FXML private TextField keyword;
    @FXML private Button searchButton;
    @FXML private TableView<Book> books;
    @FXML private TableColumn<Book, String> titleColumn;
    @FXML private TableColumn<Book, String> authorColumn;
    @FXML private TableColumn<Book, String> genreColumn;
    @FXML private TableColumn<Book, Double> priceColumn;
    @FXML private TableColumn<Book, Double> rentColumn;
    @FXML private TableColumn<Book, Integer> stockColumn;
    @FXML private Spinner<Integer> quantity;

    @FXML private TableView<Cart.Line> cartTable;
    @FXML private TableColumn<Cart.Line, String> cartTitleColumn;
    @FXML private TableColumn<Cart.Line, String> cartTypeColumn;
    @FXML private TableColumn<Cart.Line, Integer> cartQuantityColumn;
    @FXML private TableColumn<Cart.Line, Double> cartPriceColumn;
    @FXML private TableColumn<Cart.Line, Double> cartTotalColumn;
    @FXML private Label total;
    @FXML private Button placeOrderButton;
    @FXML private Label status;

    public ShopController(App app) {
        this.app = app;
    }

    @FXML
    private void initialize() {
        Ui.text(titleColumn, Book::title);
        Ui.text(authorColumn, Book::author);
        Ui.text(genreColumn, b -> b.genre() == null ? "" : b.genre());
        Ui.money(priceColumn, Book::price);
        Ui.money(rentColumn, Cart::rentPrice);
        Ui.number(stockColumn, Book::stock);
        books.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        books.setPlaceholder(new Label("No books found"));
        quantity.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 99, 1));

        Ui.text(cartTitleColumn, line -> line.book().title());
        Ui.text(cartTypeColumn, line -> line.type().equals(Cart.RENT) ? "Rent" : "Buy");
        Ui.number(cartQuantityColumn, Cart.Line::quantity);
        Ui.money(cartPriceColumn, Cart.Line::unitPrice);
        Ui.money(cartTotalColumn, Cart.Line::lineTotal);
        cartTable.setItems(cart.lines());
        cartTable.setPlaceholder(new Label("Cart is empty"));
        cart.lines().addListener((ListChangeListener<Cart.Line>) change ->
                total.setText("Total: " + Ui.money(cart.total())));

        search("");
    }

    @FXML
    private void onSearch() {
        search(keyword.getText().trim());
    }

    @FXML
    private void onShowAll() {
        keyword.clear();
        search("");
    }

    private void search(String text) {
        lastKeyword = text;
        searchButton.setDisable(true);
        books.setPlaceholder(new Label("Searching..."));
        Ui.whenDone(app.api().searchBooks(text), found -> {
            searchButton.setDisable(false);
            books.getItems().setAll(found);
            books.setPlaceholder(new Label("No books found"));
        }, error -> {
            searchButton.setDisable(false);
            books.getItems().clear();
            books.setPlaceholder(new Label(error));
        });
    }

    @FXML
    private void onAddBuy() {
        addSelected(Cart.BUY);
    }

    @FXML
    private void onAddRent() {
        addSelected(Cart.RENT);
    }

    private void addSelected(String type) {
        List<Book> selected = List.copyOf(books.getSelectionModel().getSelectedItems());
        if (selected.isEmpty()) {
            Ui.showError(status, "Select one or more books first");
            return;
        }
        int count = quantity.getValue();
        StringBuilder skipped = new StringBuilder();
        for (Book book : selected) {
            if (cart.quantityOf(book) + count > book.stock()) {
                skipped.append(book.title()).append(" (").append(book.stock()).append(" in stock) ");
                continue;
            }
            cart.add(book, type, count);
        }
        if (skipped.isEmpty()) {
            Ui.showInfo(status, "Added to cart");
        } else {
            Ui.showError(status, "Not enough copies: " + skipped.toString().trim());
        }
    }

    @FXML
    private void onRemove() {
        Cart.Line line = cartTable.getSelectionModel().getSelectedItem();
        if (line != null) {
            cart.lines().remove(line);
        }
    }

    @FXML
    private void onClear() {
        cart.clear();
        status.setText("");
    }

    @FXML
    private void onPlaceOrder() {
        if (cart.isEmpty()) {
            Ui.showError(status, "Your cart is empty");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Place this order for " + Ui.money(cart.total()) + "?", ButtonType.OK, ButtonType.CANCEL);
        confirm.initOwner(app.stage());
        confirm.setHeaderText(null);
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }

        placeOrderButton.setDisable(true);
        Ui.showInfo(status, "Placing order...");
        Ui.whenDone(app.api().placeOrder(cart), order -> {
            placeOrderButton.setDisable(false);
            cart.clear();
            Ui.showInfo(status, "Order #" + order.id() + " placed. Total " + Ui.money(order.totalAmount()));
            search(lastKeyword);   //stock went down
            BillWindow.show(app, order.id());
        }, error -> {
            placeOrderButton.setDisable(false);
            Ui.showError(status, error);
            search(lastKeyword);   //stock may have changed since the search
        });
    }
}
