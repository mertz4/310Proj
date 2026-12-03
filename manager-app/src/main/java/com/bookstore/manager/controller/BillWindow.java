package com.bookstore.manager.controller;

import com.bookstore.manager.App;

import javafx.geometry.Insets;
import javafx.print.PrinterJob;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.web.WebView;
import javafx.stage.Stage;

final class BillWindow {

    private BillWindow() {
    }

    static void show(App app, int orderId) {
        WebView view = new WebView();
        view.getEngine().loadContent("<p style='font-family: Arial; margin: 40px'>Loading bill...</p>");

        Button print = new Button("Print");
        print.setDisable(true);
        Label message = new Label();
        HBox bar = new HBox(10, print, message);
        bar.setPadding(new Insets(8));

        Stage window = new Stage();
        print.setOnAction(e -> {
            PrinterJob job = PrinterJob.createPrinterJob();
            if (job == null) {
                Ui.showError(message, "No printer available");
                return;
            }
            if (job.showPrintDialog(window)) {
                view.getEngine().print(job);
                job.endJob();
            }
        });

        BorderPane root = new BorderPane(view);
        root.setTop(bar);
        window.initOwner(app.stage());
        window.setTitle("Bill - Order #" + orderId);
        window.setScene(new Scene(root, 760, 600));
        window.show();

        Ui.whenDone(app.api().bill(orderId), html -> {
            view.getEngine().loadContent(html);
            print.setDisable(false);
        }, error -> view.getEngine().loadContent("<p style='font-family: Arial; margin: 40px'>"
                + "Could not load the bill: " + escape(error) + "</p>"));
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
