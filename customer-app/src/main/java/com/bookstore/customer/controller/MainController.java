package com.bookstore.customer.controller;

import com.bookstore.customer.App;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;

public class MainController {

    private final App app;

    @FXML private Label userLabel;
    @FXML private Tab ordersTab;
    @FXML private OrdersController ordersController;   //from the fx:include with fx:id="orders"

    public MainController(App app) {
        this.app = app;
    }

    @FXML
    private void initialize() {
        userLabel.setText("Logged in as " + app.session().user().username());
        //reload the history whenever the tab is opened, so new orders show up
        ordersTab.setOnSelectionChanged(e -> {
            if (ordersTab.isSelected()) {
                ordersController.refresh();
            }
        });
    }

    @FXML
    private void onLogout() {
        Ui.whenDone(app.api().logout(), ignored -> app.showLogin(), error -> app.showLogin());
    }
}
