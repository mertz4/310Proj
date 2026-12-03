package com.bookstore.customer.controller;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

import com.bookstore.customer.api.ApiException;

import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;

final class Ui {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private Ui() {
    }

    //runs the callbacks back on the javafx thread once the request finishes
    static <T> void whenDone(CompletableFuture<T> request, Consumer<T> onSuccess, Consumer<String> onError) {
        request.whenComplete((result, error) -> Platform.runLater(() -> {
            if (error == null) {
                onSuccess.accept(result);
            } else {
                onError.accept(message(error));
            }
        }));
    }

    static String message(Throwable error) {
        Throwable cause = error instanceof CompletionException && error.getCause() != null ? error.getCause() : error;
        if (cause instanceof ApiException) {
            return cause.getMessage();
        }
        return "Can't reach the server. Is the backend running?";
    }

    static void showError(Label label, String text) {
        label.getStyleClass().setAll("label", "error");
        label.setText(text);
    }

    static void showInfo(Label label, String text) {
        label.getStyleClass().setAll("label", "info");
        label.setText(text);
    }

    static String money(double amount) {
        return String.format("$%.2f", amount);
    }

    static String dateTime(String iso) {
        return LocalDateTime.parse(iso).format(DATE_TIME);
    }

    static <S> void text(TableColumn<S, String> column, Function<S, String> value) {
        column.setCellValueFactory(c -> new ReadOnlyStringWrapper(value.apply(c.getValue())));
    }

    static <S> void number(TableColumn<S, Integer> column, Function<S, Integer> value) {
        column.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(value.apply(c.getValue())));
    }

    //sorts by the number but shows it as $0.00
    static <S> void money(TableColumn<S, Double> column, ToDoubleFunction<S> value) {
        column.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(value.applyAsDouble(c.getValue())));
        column.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(Double amount, boolean empty) {
                super.updateItem(amount, empty);
                setText(empty || amount == null ? null : money(amount));
            }
        });
    }
}
