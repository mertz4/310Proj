package com.bookstore.customer.controller;

import com.bookstore.customer.App;
import com.bookstore.customer.model.Order;
import com.bookstore.customer.model.OrderItem;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

public class OrdersController {

    private final App app;

    @FXML private Label profile;
    @FXML private TableView<Order> orderTable;
    @FXML private TableColumn<Order, Integer> idColumn;
    @FXML private TableColumn<Order, String> dateColumn;
    @FXML private TableColumn<Order, Integer> countColumn;
    @FXML private TableColumn<Order, Double> totalColumn;
    @FXML private TableColumn<Order, String> paymentColumn;

    @FXML private TableView<OrderItem> itemTable;
    @FXML private TableColumn<OrderItem, String> itemTitleColumn;
    @FXML private TableColumn<OrderItem, String> itemAuthorColumn;
    @FXML private TableColumn<OrderItem, String> itemTypeColumn;
    @FXML private TableColumn<OrderItem, Integer> itemQuantityColumn;
    @FXML private TableColumn<OrderItem, Double> itemPriceColumn;
    @FXML private TableColumn<OrderItem, Double> itemTotalColumn;
    @FXML private TableColumn<OrderItem, String> itemRentalColumn;

    @FXML private Button billButton;
    @FXML private Label ordersStatus;

    public OrdersController(App app) {
        this.app = app;
    }

    @FXML
    private void initialize() {
        var user = app.session().user();
        profile.setText(user.username() + "  (" + user.email() + ")");

        Ui.number(idColumn, Order::id);
        Ui.text(dateColumn, o -> Ui.dateTime(o.createdAt()));
        Ui.number(countColumn, o -> o.items().stream().mapToInt(OrderItem::quantity).sum());
        Ui.money(totalColumn, Order::totalAmount);
        Ui.text(paymentColumn, o -> o.paymentStatus().equals("PAID") ? "Paid" : "Pending");
        orderTable.setPlaceholder(new Label("No orders yet"));

        Ui.text(itemTitleColumn, OrderItem::title);
        Ui.text(itemAuthorColumn, OrderItem::author);
        Ui.text(itemTypeColumn, i -> i.type().equals("RENT") ? "Rent" : "Buy");
        Ui.number(itemQuantityColumn, OrderItem::quantity);
        Ui.money(itemPriceColumn, OrderItem::unitPrice);
        Ui.money(itemTotalColumn, OrderItem::lineTotal);
        Ui.text(itemRentalColumn, OrdersController::rentalState);
        itemTable.setPlaceholder(new Label("Select an order above"));

        billButton.disableProperty().bind(orderTable.getSelectionModel().selectedItemProperty().isNull());
        orderTable.getSelectionModel().selectedItemProperty().addListener((obs, old, order) -> {
            if (order == null) {
                itemTable.getItems().clear();
            } else {
                itemTable.getItems().setAll(order.items());
            }
        });
    }

    private static String rentalState(OrderItem item) {
        if (!item.type().equals("RENT")) {
            return "";
        }
        if (item.returnedAt() != null) {
            return "Returned";
        }
        return (item.overdue() ? "OVERDUE, was due " : "Due back ") + item.dueDate();
    }

    void refresh() {
        Order selected = orderTable.getSelectionModel().getSelectedItem();
        Ui.showInfo(ordersStatus, "Loading...");
        Ui.whenDone(app.api().myOrders(), list -> {
            ordersStatus.setText("");
            orderTable.getItems().setAll(list);
            //keep the same order selected after reloading
            if (selected != null) {
                list.stream().filter(o -> o.id() == selected.id()).findFirst()
                        .ifPresent(o -> orderTable.getSelectionModel().select(o));
            }
        }, error -> Ui.showError(ordersStatus, error));
    }

    @FXML
    private void onRefresh() {
        refresh();
    }

    @FXML
    private void onViewBill() {
        Order order = orderTable.getSelectionModel().getSelectedItem();
        if (order != null) {
            BillWindow.show(app, order.id());
        }
    }
}
