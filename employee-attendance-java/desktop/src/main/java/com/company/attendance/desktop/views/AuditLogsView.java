package com.company.attendance.desktop.views;

import com.company.attendance.desktop.api.ApiClient;
import com.fasterxml.jackson.core.type.TypeReference;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.List;
import java.util.Map;

public class AuditLogsView {

    private final VBox root;
    private final TableView<Map<String, Object>> table = new TableView<>();

    public AuditLogsView() {
        root = new VBox(20);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #0B0F19;");

        HBox topBar = new HBox(16);
        topBar.setAlignment(Pos.CENTER_LEFT);

        VBox titleBox = new VBox(4);
        Label title = new Label("System Audit Trail");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Immutable security and administrative action ledger");
        subtitle.getStyleClass().add("page-subtitle");
        titleBox.getChildren().addAll(title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button refreshBtn = new Button("↻ Refresh Logs");
        refreshBtn.getStyleClass().add("btn-secondary");
        refreshBtn.setOnAction(e -> loadLogs());

        topBar.getChildren().addAll(titleBox, spacer, refreshBtn);

        setupTable();
        VBox.setVgrow(table, Priority.ALWAYS);

        root.getChildren().addAll(topBar, table);
        loadLogs();
    }

    private void setupTable() {
        TableColumn<Map<String, Object>, String> timeCol = new TableColumn<>("TIMESTAMP");
        timeCol.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("occurredAt"))));
        timeCol.setPrefWidth(180);

        TableColumn<Map<String, Object>, String> actionCol = new TableColumn<>("ACTION");
        actionCol.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("action"))));
        actionCol.setPrefWidth(220);

        TableColumn<Map<String, Object>, String> entityCol = new TableColumn<>("ENTITY");
        entityCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().get("entityType") != null ? String.valueOf(d.getValue().get("entityType")) : "-"));
        entityCol.setPrefWidth(140);

        TableColumn<Map<String, Object>, String> descCol = new TableColumn<>("DESCRIPTION");
        descCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().get("description") != null ? String.valueOf(d.getValue().get("description")) : "-"));
        descCol.setPrefWidth(350);

        TableColumn<Map<String, Object>, String> ipCol = new TableColumn<>("IP ADDRESS");
        ipCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().get("ipAddress") != null ? String.valueOf(d.getValue().get("ipAddress")) : "-"));
        ipCol.setPrefWidth(130);

        table.getColumns().addAll(List.of(timeCol, actionCol, entityCol, descCol, ipCol));
    }

    public void loadLogs() {
        ApiClient.getInstance().getAsync("/audit-logs?size=100", new TypeReference<Map<String, Object>>() {})
                .thenAccept(res -> {
                    if (res != null && res.containsKey("data")) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> data = (Map<String, Object>) res.get("data");
                        @SuppressWarnings("unchecked")
                        List<Map<String, Object>> content = (List<Map<String, Object>>) data.get("content");
                        if (content != null) {
                            Platform.runLater(() -> table.getItems().setAll(content));
                        }
                    }
                }).exceptionally(ex -> null);
    }

    public Parent getView() {
        return root;
    }
}
