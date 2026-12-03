package com.bookstore.manager.controller;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.bookstore.manager.App;
import com.bookstore.manager.model.Book;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

public class BooksController {

    private final App app;
    private String lastKeyword = "";
    private Book editing;   //null while adding a new book

    @FXML private TextField keyword;
    @FXML private Button searchButton;
    @FXML private TableView<Book> bookTable;
    @FXML private TableColumn<Book, String> titleColumn;
    @FXML private TableColumn<Book, String> authorColumn;
    @FXML private TableColumn<Book, String> genreColumn;
    @FXML private TableColumn<Book, String> yearColumn;
    @FXML private TableColumn<Book, Double> priceColumn;
    @FXML private TableColumn<Book, Integer> stockColumn;

    @FXML private Label formTitle;
    @FXML private TextField titleField;
    @FXML private TextField authorField;
    @FXML private TextField priceField;
    @FXML private TextField stockField;
    @FXML private TextField isbnField;
    @FXML private TextField genreField;
    @FXML private TextField yearField;
    @FXML private Button saveButton;
    @FXML private Label message;

    public BooksController(App app) {
        this.app = app;
    }

    @FXML
    private void initialize() {
        Ui.text(titleColumn, Book::title);
        Ui.text(authorColumn, Book::author);
        Ui.text(genreColumn, b -> orEmpty(b.genre()));
        Ui.text(yearColumn, b -> b.year() == null ? "" : b.year().toString());
        Ui.money(priceColumn, Book::price);
        Ui.number(stockColumn, Book::stock);
        bookTable.setPlaceholder(new Label("No books found"));
        bookTable.getSelectionModel().selectedItemProperty().addListener((obs, old, book) -> {
            if (book != null) {
                fillForm(book);
            }
        });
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
        Ui.whenDone(app.api().searchBooks(text), found -> {
            searchButton.setDisable(false);
            bookTable.getItems().setAll(found);
        }, error -> {
            searchButton.setDisable(false);
            bookTable.getItems().clear();
            bookTable.setPlaceholder(new Label(error));
        });
    }

    @FXML
    private void onNew() {
        bookTable.getSelectionModel().clearSelection();
        editing = null;
        formTitle.setText("New book");
        for (TextField field : fields()) {
            field.clear();
        }
        message.setText("");
        titleField.requestFocus();
    }

    private void fillForm(Book book) {
        editing = book;
        formTitle.setText("Edit book");
        titleField.setText(book.title());
        authorField.setText(book.author());
        priceField.setText(String.format("%.2f", book.price()));
        stockField.setText(Integer.toString(book.stock()));
        isbnField.setText(orEmpty(book.isbn()));
        genreField.setText(orEmpty(book.genre()));
        yearField.setText(book.year() == null ? "" : book.year().toString());
        message.setText("");
    }

    @FXML
    private void onSave() {
        Map<String, Object> book;
        try {
            book = readForm();
        } catch (IllegalArgumentException e) {
            Ui.showError(message, e.getMessage());
            return;
        }

        boolean adding = editing == null;
        CompletableFuture<Book> request = adding ? app.api().addBook(book)
                                                 : app.api().updateBook(editing.id(), book);
        saveButton.setDisable(true);
        Ui.whenDone(request, saved -> {
            saveButton.setDisable(false);
            reloadAndSelect(saved, (adding ? "Added " : "Saved ") + saved.title());
        }, error -> {
            saveButton.setDisable(false);
            Ui.showError(message, error);
        });
    }

    //reload the list and select the saved book, so the form keeps editing it instead of adding a copy
    private void reloadAndSelect(Book saved, String done) {
        Ui.whenDone(app.api().searchBooks(lastKeyword), found -> {
            bookTable.getItems().setAll(found);
            found.stream().filter(b -> b.id().equals(saved.id())).findFirst().ifPresentOrElse(
                    b -> bookTable.getSelectionModel().select(b),
                    () -> fillForm(saved));   //not in the current search results
            Ui.showInfo(message, done);
        }, error -> Ui.showError(message, error));
    }

    //checks the form and builds the json body, blank optional fields are left out
    private Map<String, Object> readForm() {
        Map<String, Object> book = new LinkedHashMap<>();
        book.put("title", required(titleField, "Title"));
        book.put("author", required(authorField, "Author"));
        book.put("price", number(priceField, "Price"));
        book.put("stock", wholeNumber(stockField, "Stock"));
        if (!isbnField.getText().isBlank()) {
            book.put("isbn", isbnField.getText().trim());
        }
        if (!genreField.getText().isBlank()) {
            book.put("genre", genreField.getText().trim());
        }
        if (!yearField.getText().isBlank()) {
            book.put("year", wholeNumber(yearField, "Year"));
        }
        return book;
    }

    private static String required(TextField field, String name) {
        if (field.getText().isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
        return field.getText().trim();
    }

    private static double number(TextField field, String name) {
        try {
            double value = Double.parseDouble(required(field, name).replace("$", ""));
            if (value < 0) {
                throw new NumberFormatException();
            }
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(name + " must be a number, 0 or more");
        }
    }

    private static int wholeNumber(TextField field, String name) {
        try {
            int value = Integer.parseInt(required(field, name));
            if (value < 0) {
                throw new NumberFormatException();
            }
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(name + " must be a whole number, 0 or more");
        }
    }

    private TextField[] fields() {
        return new TextField[] {titleField, authorField, priceField, stockField, isbnField, genreField, yearField};
    }

    private static String orEmpty(String text) {
        return text == null ? "" : text;
    }
}
