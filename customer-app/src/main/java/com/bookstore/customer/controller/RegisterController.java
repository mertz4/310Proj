package com.bookstore.customer.controller;

import com.bookstore.customer.App;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

//server does the real validation, this just catches the obvious mistakes first
public class RegisterController {

    private final App app;

    @FXML private TextField username;
    @FXML private TextField email;
    @FXML private PasswordField password;
    @FXML private PasswordField confirm;
    @FXML private Button registerButton;
    @FXML private Label message;

    public RegisterController(App app) {
        this.app = app;
    }

    @FXML
    private void onRegister() {
        String name = username.getText().trim();
        if (name.isEmpty() || email.getText().isBlank() || password.getText().isEmpty()) {
            Ui.showError(message, "All fields are required");
            return;
        }
        if (!password.getText().equals(confirm.getText())) {
            Ui.showError(message, "Passwords don't match");
            return;
        }
        registerButton.setDisable(true);
        Ui.showInfo(message, "Creating account...");
        //log straight in once the account exists
        var request = app.api().register(name, email.getText().trim(), password.getText())
                .thenCompose(user -> app.api().login(name, password.getText()));
        Ui.whenDone(request, app::showMain, error -> {
            registerButton.setDisable(false);
            Ui.showError(message, error);
        });
    }

    @FXML
    private void onBack() {
        app.showLogin();
    }
}
