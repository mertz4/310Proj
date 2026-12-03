package com.bookstore.manager.controller;

import com.bookstore.manager.App;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;

public class MainController {

    private final App app;

    @FXML private Label userLabel;
    @FXML private Tab ordersTab;
    @FXML private Tab reportTab;
    @FXML private OrdersController ordersController;   //from the fx:include with fx:id="orders"
    @FXML private ReportController reportController;

    public MainController(App app) {
        this.app = app;
    }

    @FXML
    private void initialize() {
        userLabel.setText("Logged in as " + app.session().user().username());
        //orders can change any time, so reload whenever a tab is opened
        ordersTab.setOnSelectionChanged(e -> {
            if (ordersTab.isSelected()) {
                ordersController.refresh();
            }
        });
        reportTab.setOnSelectionChanged(e -> {
            if (reportTab.isSelected()) {
                reportController.run();
            }
        });
    }

    @FXML
    private void onLogout() {
        Ui.whenDone(app.api().logout(), ignored -> app.showLogin(), error -> app.showLogin());
    }
}
