package com.bookstore.customer;

import java.io.IOException;
import java.io.UncheckedIOException;

import com.bookstore.customer.api.BookstoreApi;
import com.bookstore.customer.model.Session;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {

    private final BookstoreApi api = new BookstoreApi();
    private Stage stage;
    private Session session;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        stage.setTitle("Bookstore");
        showLogin();
        stage.show();
    }

    public BookstoreApi api() {
        return api;
    }

    public Session session() {
        return session;
    }

    public Stage stage() {
        return stage;
    }

    public void showLogin() {
        session = null;
        show("login.fxml", 420, 360);
    }

    public void showRegister() {
        show("register.fxml", 420, 420);
    }

    public void showMain(Session session) {
        this.session = session;
        show("main.fxml", 1050, 680);
    }

    private void show(String view, double width, double height) {
        FXMLLoader loader = new FXMLLoader(App.class.getResource("view/" + view));
        //every controller gets this App, so it can reach the api and switch screens
        loader.setControllerFactory(type -> {
            try {
                return type.getConstructor(App.class).newInstance(this);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Can't create " + type, e);
            }
        });
        Parent root;
        try {
            root = loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        Scene scene = new Scene(root, width, height);
        scene.getStylesheets().add(App.class.getResource("view/style.css").toExternalForm());
        stage.setScene(scene);
        stage.centerOnScreen();
    }
}
