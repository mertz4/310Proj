package com.bookstore.manager.controller;

import java.time.LocalDate;

import com.bookstore.manager.App;
import com.bookstore.manager.model.Order;
import com.bookstore.manager.model.SalesReport.BestSeller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

public class ReportController {

    private final App app;

    @FXML private DatePicker fromDate;
    @FXML private DatePicker toDate;
    @FXML private Button runButton;
    @FXML private Label reportStatus;
    @FXML private Label orderCount;
    @FXML private Label revenue;

    @FXML private TableView<BestSeller> bestTable;
    @FXML private TableColumn<BestSeller, Integer> rankColumn;
    @FXML private TableColumn<BestSeller, String> bestTitleColumn;
    @FXML private TableColumn<BestSeller, String> bestAuthorColumn;
    @FXML private TableColumn<BestSeller, Integer> boughtColumn;
    @FXML private TableColumn<BestSeller, Integer> rentedColumn;

    @FXML private TableView<Order> reportOrderTable;
    @FXML private TableColumn<Order, Integer> reportIdColumn;
    @FXML private TableColumn<Order, String> reportCustomerColumn;
    @FXML private TableColumn<Order, String> reportDateColumn;
    @FXML private TableColumn<Order, Double> reportTotalColumn;
    @FXML private TableColumn<Order, String> reportPaymentColumn;

    public ReportController(App app) {
        this.app = app;
    }

    @FXML
    private void initialize() {
        //this month so far
        LocalDate today = LocalDate.now();
        fromDate.setValue(today.withDayOfMonth(1));
        toDate.setValue(today);

        Ui.number(rankColumn, b -> bestTable.getItems().indexOf(b) + 1);
        rankColumn.setSortable(false);
        Ui.text(bestTitleColumn, BestSeller::title);
        Ui.text(bestAuthorColumn, BestSeller::author);
        Ui.number(boughtColumn, BestSeller::copiesBought);
        Ui.number(rentedColumn, BestSeller::copiesRented);
        bestTable.setPlaceholder(new Label("No sales in this period"));

        Ui.number(reportIdColumn, Order::id);
        Ui.text(reportCustomerColumn, Order::customerUsername);
        Ui.text(reportDateColumn, o -> Ui.dateTime(o.createdAt()));
        Ui.money(reportTotalColumn, Order::totalAmount);
        Ui.text(reportPaymentColumn, o -> o.paymentStatus().equals("PAID") ? "Paid" : "Pending");
        reportOrderTable.setPlaceholder(new Label("No orders in this period"));
    }

    @FXML
    private void onRun() {
        run();
    }

    void run() {
        LocalDate from = fromDate.getValue();
        LocalDate to = toDate.getValue();
        if (from == null || to == null) {
            Ui.showError(reportStatus, "Pick both dates");
            return;
        }
        if (from.isAfter(to)) {
            Ui.showError(reportStatus, "From must be on or before To");
            return;
        }
        runButton.setDisable(true);
        reportStatus.setText("");
        Ui.whenDone(app.api().salesReport(from, to), report -> {
            runButton.setDisable(false);
            orderCount.setText("Orders: " + report.orderCount());
            revenue.setText("Revenue: " + Ui.money(report.revenue()));
            bestTable.getItems().setAll(report.bestSellers());
            reportOrderTable.getItems().setAll(report.orders());
        }, error -> {
            runButton.setDisable(false);
            Ui.showError(reportStatus, error);
        });
    }
}
