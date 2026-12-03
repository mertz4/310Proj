package com.bookstore.manager.controller;

import java.util.concurrent.CompletableFuture;

import com.bookstore.manager.App;
import com.bookstore.manager.model.Order;
import com.bookstore.manager.model.OrderItem;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

public class OrdersController {

    private static final String ALL = "All orders";
    private static final String PENDING = "Pending";
    private static final String PAID = "Paid";

    private final App app;

    @FXML private ChoiceBox<String> filter;
    @FXML private Button paidButton;
    @FXML private Button pendingButton;
    @FXML private Button billButton;
    @FXML private TableView<Order> orderTable;
    @FXML private TableColumn<Order, Integer> idColumn;
    @FXML private TableColumn<Order, String> customerColumn;
    @FXML private TableColumn<Order, String> dateColumn;
    @FXML private TableColumn<Order, Integer> countColumn;
    @FXML private TableColumn<Order, Double> totalColumn;
    @FXML private TableColumn<Order, String> paymentColumn;
    @FXML private TableColumn<Order, String> rentalsColumn;

    @FXML private Button returnButton;
    @FXML private TableView<OrderItem> itemTable;
    @FXML private TableColumn<OrderItem, String> itemTitleColumn;
    @FXML private TableColumn<OrderItem, String> itemAuthorColumn;
    @FXML private TableColumn<OrderItem, String> itemTypeColumn;
    @FXML private TableColumn<OrderItem, Integer> itemQuantityColumn;
    @FXML private TableColumn<OrderItem, Double> itemPriceColumn;
    @FXML private TableColumn<OrderItem, Double> itemTotalColumn;
    @FXML private TableColumn<OrderItem, String> itemRentalColumn;
    @FXML private Label ordersStatus;

    public OrdersController(App app) {
        this.app = app;
    }

    @FXML
    private void initialize() {
        filter.getItems().setAll(ALL, PENDING, PAID);
        filter.setValue(ALL);
        filter.setOnAction(e -> refresh());

        Ui.number(idColumn, Order::id);
        Ui.text(customerColumn, Order::customerUsername);
        Ui.text(dateColumn, o -> Ui.dateTime(o.createdAt()));
        Ui.number(countColumn, o -> o.items().stream().mapToInt(OrderItem::quantity).sum());
        Ui.money(totalColumn, Order::totalAmount);
        Ui.text(paymentColumn, o -> o.paymentStatus().equals("PAID") ? "Paid" : "Pending");
        Ui.text(rentalsColumn, OrdersController::rentalSummary);
        orderTable.setPlaceholder(new Label("No orders"));

        Ui.text(itemTitleColumn, OrderItem::title);
        Ui.text(itemAuthorColumn, OrderItem::author);
        Ui.text(itemTypeColumn, i -> i.type().equals("RENT") ? "Rent" : "Buy");
        Ui.number(itemQuantityColumn, OrderItem::quantity);
        Ui.money(itemPriceColumn, OrderItem::unitPrice);
        Ui.money(itemTotalColumn, OrderItem::lineTotal);
        Ui.text(itemRentalColumn, OrdersController::rentalState);
        itemTable.setPlaceholder(new Label("Select an order above"));

        var selectedOrder = orderTable.getSelectionModel().selectedItemProperty();
        paidButton.disableProperty().bind(selectedOrder.isNull());
        pendingButton.disableProperty().bind(selectedOrder.isNull());
        billButton.disableProperty().bind(selectedOrder.isNull());
        selectedOrder.addListener((obs, old, order) -> {
            if (order == null) {
                itemTable.getItems().clear();
            } else {
                itemTable.getItems().setAll(order.items());
            }
        });

        //only a rental that is still out can be returned
        returnButton.setDisable(true);
        itemTable.getSelectionModel().selectedItemProperty().addListener((obs, old, item) ->
                returnButton.setDisable(item == null || !isOut(item)));

        refresh();
    }

    void refresh() {
        Order selected = orderTable.getSelectionModel().getSelectedItem();
        String status = switch (filter.getValue()) {
            case PENDING -> "PENDING";
            case PAID -> "PAID";
            default -> null;
        };
        Ui.whenDone(app.api().orders(status), list -> {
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
        ordersStatus.setText("");
        refresh();
    }

    @FXML
    private void onMarkPaid() {
        setStatus("PAID");
    }

    @FXML
    private void onMarkPending() {
        setStatus("PENDING");
    }

    private void setStatus(String status) {
        Order order = orderTable.getSelectionModel().getSelectedItem();
        if (order != null) {
            update(app.api().setPaymentStatus(order.id(), status),
                    "Order #" + order.id() + " marked " + status.toLowerCase());
        }
    }

    @FXML
    private void onMarkReturned() {
        Order order = orderTable.getSelectionModel().getSelectedItem();
        OrderItem item = itemTable.getSelectionModel().getSelectedItem();
        if (order != null && item != null) {
            update(app.api().returnRental(order.id(), item.id()),
                    item.title() + " returned, the copy is back in stock");
        }
    }

    private void update(CompletableFuture<Order> request, String done) {
        Ui.whenDone(request, updated -> {
            Ui.showInfo(ordersStatus, done);
            refresh();
        }, error -> Ui.showError(ordersStatus, error));
    }

    @FXML
    private void onViewBill() {
        Order order = orderTable.getSelectionModel().getSelectedItem();
        if (order != null) {
            BillWindow.show(app, order.id());
        }
    }

    private static boolean isOut(OrderItem item) {
        return item.type().equals("RENT") && item.returnedAt() == null;
    }

    private static String rentalSummary(Order order) {
        long out = order.items().stream().filter(OrdersController::isOut).count();
        long overdue = order.items().stream().filter(OrderItem::overdue).count();
        if (out == 0) {
            return "";
        }
        return out + " out" + (overdue > 0 ? ", " + overdue + " OVERDUE" : "");
    }

    private static String rentalState(OrderItem item) {
        if (!item.type().equals("RENT")) {
            return "";
        }
        if (item.returnedAt() != null) {
            return "Returned " + Ui.dateTime(item.returnedAt());
        }
        return (item.overdue() ? "OVERDUE, was due " : "Due back ") + item.dueDate();
    }
}
