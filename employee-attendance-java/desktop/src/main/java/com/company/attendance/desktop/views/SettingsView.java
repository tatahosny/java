package com.company.attendance.desktop.views;

import com.company.attendance.desktop.api.ApiClient;
import com.company.attendance.desktop.util.AlertHelper;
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

public class SettingsView {

    private final VBox root;
    private final TableView<Map<String, Object>> settingsTable = new TableView<>();

    public SettingsView() {
        root = new VBox(20);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #0B0F19;");

        HBox topBar = new HBox(16);
        topBar.setAlignment(Pos.CENTER_LEFT);

        VBox titleBox = new VBox(4);
        Label title = new Label("System Settings & Configuration");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Configure global parameters, QR thresholds, and attendance rules");
        subtitle.getStyleClass().add("page-subtitle");
        titleBox.getChildren().addAll(title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button editBtn = new Button("✎ Edit Setting Value");
        editBtn.getStyleClass().add("btn-primary");
        editBtn.setOnAction(e -> {
            Map<String, Object> selected = settingsTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                AlertHelper.showError("Selection Required", "Please select a setting to edit.");
                return;
            }
            showEditDialog(selected);
        });

        topBar.getChildren().addAll(titleBox, spacer, editBtn);

        setupTable();
        VBox.setVgrow(settingsTable, Priority.ALWAYS);

        root.getChildren().addAll(topBar, settingsTable);
        loadSettings();
    }

    private void setupTable() {
        TableColumn<Map<String, Object>, String> keyCol = new TableColumn<>("SETTING KEY");
        keyCol.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("settingKey"))));
        keyCol.setPrefWidth(220);

        TableColumn<Map<String, Object>, String> valCol = new TableColumn<>("VALUE");
        valCol.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("settingValue"))));
        valCol.setPrefWidth(200);

        TableColumn<Map<String, Object>, String> typeCol = new TableColumn<>("TYPE");
        typeCol.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().get("dataType"))));
        typeCol.setPrefWidth(100);

        TableColumn<Map<String, Object>, String> descCol = new TableColumn<>("DESCRIPTION");
        descCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().get("description") != null ? String.valueOf(d.getValue().get("description")) : "-"));
        descCol.setPrefWidth(350);

        settingsTable.getColumns().addAll(List.of(keyCol, valCol, typeCol, descCol));
    }

    public void loadSettings() {
        ApiClient.getInstance().getAsync("/settings", new TypeReference<Map<String, Object>>() {})
                .thenAccept(res -> {
                    if (res != null && res.containsKey("data")) {
                        @SuppressWarnings("unchecked")
                        List<Map<String, Object>> data = (List<Map<String, Object>>) res.get("data");
                        Platform.runLater(() -> settingsTable.getItems().setAll(data));
                    }
                }).exceptionally(ex -> null);
    }

    private void showEditDialog(Map<String, Object> setting) {
        String key = (String) setting.get("settingKey");
        String currentVal = (String) setting.get("settingValue");

        TextInputDialog dialog = new TextInputDialog(currentVal);
        dialog.setTitle("Edit System Setting");
        dialog.setHeaderText("Update setting: " + key + "\n" + setting.get("description"));
        dialog.setContentText("New Value:");

        dialog.showAndWait().ifPresent(newVal -> {
            ApiClient.getInstance().putAsync("/settings/" + key, Map.of("value", newVal.trim()), new TypeReference<Map<String, Object>>() {})
                    .thenAccept(res -> {
                        Platform.runLater(() -> {
                            AlertHelper.showInfo("Saved", "Setting " + key + " updated successfully.");
                            loadSettings();
                        });
                    }).exceptionally(ex -> {
                        Platform.runLater(() -> AlertHelper.showError("Failed", ex.getMessage()));
                        return null;
                    });
        });
    }

    public Parent getView() {
        return root;
    }
}
