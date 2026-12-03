package com.bookstore.customer.controller;

import com.bookstore.customer.App;

import javafx.scene.Scene;
import javafx.scene.web.WebView;
import javafx.stage.Stage;

final class BillWindow {

    private BillWindow() {
    }

    static void show(App app, int orderId) {
        WebView view = new WebView();
        view.getEngine().loadContent("<p style='font-family: Arial; margin: 40px'>Loading bill...</p>");

        Stage window = new Stage();
        window.initOwner(app.stage());
        window.setTitle("Bill - Order #" + orderId);
        window.setScene(new Scene(view, 760, 560));
        window.show();

        Ui.whenDone(app.api().bill(orderId), html -> view.getEngine().loadContent(html),
                error -> view.getEngine().loadContent("<p style='font-family: Arial; margin: 40px'>"
                        + "Could not load the bill: " + escape(error) + "</p>"));
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
