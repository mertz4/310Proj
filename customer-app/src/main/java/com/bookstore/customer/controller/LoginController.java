package com.bookstore.customer.controller;

import com.bookstore.customer.App;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class LoginController {

    private final App app;

    @FXML private TextField username;
    @FXML private PasswordField password;
    @FXML private Button loginButton;
    @FXML private Label message;

    public LoginController(App app) {
        this.app = app;
    }

    @FXML
    private void onLogin() {
        if (username.getText().isBlank() || password.getText().isEmpty()) {
            Ui.showError(message, "Enter your username and password");
            return;
        }
        loginButton.setDisable(true);
        Ui.showInfo(message, "Logging in...");
        Ui.whenDone(app.api().login(username.getText().trim(), password.getText()), session -> {
            if (!session.user().role().equals("CUSTOMER")) {
                //managers have their own app
                app.api().logout();
                loginButton.setDisable(false);
                Ui.showError(message, "This app is for customers. Managers use the manager app.");
                return;
            }
            app.showMain(session);
        }, error -> {
            loginButton.setDisable(false);
            Ui.showError(message, error);
        });
    }

    @FXML
    private void onCreateAccount() {
        app.showRegister();
    }
}
