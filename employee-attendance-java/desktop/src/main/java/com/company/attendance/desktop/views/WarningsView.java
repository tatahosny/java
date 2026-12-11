package com.company.attendance.desktop.views;

import com.company.attendance.desktop.api.ApiClient;
import com.company.attendance.desktop.model.EmployeeDto;
import com.company.attendance.desktop.model.WarningDto;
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

public class WarningsView {

    private final VBox root;
    private final TableView<WarningDto> warningsTable = new TableView<>();
    private final ComboBox<String> statusFilter = new ComboBox<>();

    public WarningsView() {
        root = new VBox(20);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #0B0F19;");

        // Header
        HBox topBar = new HBox(16);
        topBar.setAlignment(Pos.CENTER_LEFT);

        VBox titleBox = new VBox(4);
        Label title = new Label("التحذيرات والإنذارات التأديبية");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("متابعة المخالفات التلقائية (الغياب بدون إذن، تجاوز الرصيد) وإصدار الإنذارات اليدوية");
        subtitle.getStyleClass().add("page-subtitle");
        titleBox.getChildren().addAll(title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button issueBtn = new Button("+ إصدار إنذار يدوي");
        issueBtn.getStyleClass().add("btn-danger");
        issueBtn.setOnAction(e -> showIssueWarningDialog());

        topBar.getChildren().addAll(titleBox, spacer, issueBtn);

        // Filter Bar
        HBox filterBar = new HBox(12);
        filterBar.setAlignment(Pos.CENTER_LEFT);
        filterBar.getStyleClass().add("card");
        filterBar.setStyle("-fx-padding: 12px 16px;");

        statusFilter.getItems().addAll("ALL", "OPEN", "ACKNOWLEDGED", "RESOLVED", "DISMISSED");
        statusFilter.getSelectionModel().selectFirst();
        statusFilter.setOnAction(e -> loadWarnings());

        Button updateStatusBtn = new Button("✎ تغيير الحالة");
        updateStatusBtn.getStyleClass().add("btn-secondary");
        updateStatusBtn.setOnAction(e -> {
            WarningDto selected = warningsTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                AlertHelper.showError("تنبيه", "يرجى تحديد إنذار لتحديث حالته.");
                return;
            }
            showUpdateStatusDialog(selected);
        });

        Button refreshBtn = new Button("↻ تحديث");
        refreshBtn.getStyleClass().add("btn-secondary");
        refreshBtn.setOnAction(e -> loadWarnings());

        filterBar.getChildren().addAll(new Label("الحالة:"), statusFilter, updateStatusBtn, refreshBtn);

        warningsTable.setPlaceholder(new Label("لا توجد إنذارات أو مخالفات مسجلة حالياً"));
        setupTable();
        VBox.setVgrow(warningsTable, Priority.ALWAYS);

        root.getChildren().addAll(topBar, filterBar, warningsTable);

        loadWarnings();
    }

    private void setupTable() {
        TableColumn<WarningDto, String> empCol = new TableColumn<>("EMPLOYEE");
        empCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getEmployee() != null ? d.getValue().getEmployee().getFullName() : "-"));
        empCol.setPrefWidth(180);

        TableColumn<WarningDto, String> typeCol = new TableColumn<>("WARNING TYPE");
        typeCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getWarningType()));
        typeCol.setPrefWidth(180);

        TableColumn<WarningDto, String> sevCol = new TableColumn<>("SEVERITY");
        sevCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getSeverity()));
        sevCol.setPrefWidth(100);

        TableColumn<WarningDto, String> titleCol = new TableColumn<>("TITLE");
        titleCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getTitle()));
        titleCol.setPrefWidth(220);

        TableColumn<WarningDto, String> statusCol = new TableColumn<>("STATUS");
        statusCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus()));
        statusCol.setPrefWidth(110);

        TableColumn<WarningDto, String> sysCol = new TableColumn<>("ORIGIN");
        sysCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().isSystemGenerated() ? "SYSTEM" : "MANUAL"));
        sysCol.setPrefWidth(90);

        TableColumn<WarningDto, String> dateCol = new TableColumn<>("ISSUED AT");
        dateCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getIssuedAt() != null ? d.getValue().getIssuedAt().toString() : ""));
        dateCol.setPrefWidth(170);

        warningsTable.getColumns().addAll(List.of(empCol, typeCol, sevCol, titleCol, statusCol, sysCol, dateCol));
    }

    public void loadWarnings() {
        String url = "/warnings?size=100";
        String status = statusFilter.getValue();
        if (status != null && !"ALL".equals(status)) {
            url += "&status=" + status;
        }

        ApiClient.getInstance().getAsync(url, new TypeReference<Map<String, Object>>() {})
                .thenAccept(res -> {
                    if (res != null && res.containsKey("data")) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> data = (Map<String, Object>) res.get("data");
                        @SuppressWarnings("unchecked")
                        List<Map<String, Object>> content = (List<Map<String, Object>>) data.get("content");
                        if (content != null) {
                            List<WarningDto> list = ApiClient.getInstance().getObjectMapper().convertValue(
                                    content, new TypeReference<List<WarningDto>>() {});
                            Platform.runLater(() -> warningsTable.getItems().setAll(list));
                        }
                    }
                }).exceptionally(ex -> null);
    }

    private void showIssueWarningDialog() {
        Dialog<Map<String, Object>> dialog = new Dialog<>();
        dialog.setTitle("Issue Manual Disciplinary Warning");
        dialog.setHeaderText("Create formal disciplinary record for an employee.");

        ButtonType issueType = new ButtonType("Issue Warning", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(issueType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(20));

        ComboBox<EmployeeDto> empPicker = new ComboBox<>();
        empPicker.setPrefWidth(300);

        // Load employees into picker
        ApiClient.getInstance().getAsync("/employees?size=500", new TypeReference<Map<String, Object>>() {})
                .thenAccept(res -> {
                    if (res != null && res.containsKey("data")) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> data = (Map<String, Object>) res.get("data");
                        @SuppressWarnings("unchecked")
                        List<Map<String, Object>> content = (List<Map<String, Object>>) data.get("content");
                        if (content != null) {
                            List<EmployeeDto> list = ApiClient.getInstance().getObjectMapper().convertValue(
                                    content, new TypeReference<List<EmployeeDto>>() {});
                            Platform.runLater(() -> {
                                empPicker.getItems().setAll(list);
                                if (!list.isEmpty()) empPicker.getSelectionModel().selectFirst();
                            });
                        }
                    }
                });

        ComboBox<String> severityPicker = new ComboBox<>();
        severityPicker.getItems().addAll("LOW", "MEDIUM", "HIGH", "CRITICAL");
        severityPicker.setValue("MEDIUM");

        TextField titleField = new TextField();
        titleField.setPromptText("Brief warning title...");

        TextArea descArea = new TextArea();
        descArea.setPromptText("Detailed explanation of violation...");
        descArea.setPrefRowCount(3);

        grid.add(new Label("Employee:"), 0, 0); grid.add(empPicker, 1, 0);
        grid.add(new Label("Severity:"), 0, 1); grid.add(severityPicker, 1, 1);
        grid.add(new Label("Title:"), 0, 2); grid.add(titleField, 1, 2);
        grid.add(new Label("Description:"), 0, 3); grid.add(descArea, 1, 3);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn == issueType) {
                EmployeeDto emp = empPicker.getValue();
                if (emp == null || titleField.getText().trim().isEmpty() || descArea.getText().trim().isEmpty()) {
                    AlertHelper.showError("خطأ في البيانات", "الموظف وعنوان الإنذار والوصف مطلوبة.");
                    return null;
                }
                return Map.of(
                        "employeeId", emp.getId(),
                        "severity", severityPicker.getValue(),
                        "title", titleField.getText().trim(),
                        "description", descArea.getText().trim()
                );
            }
            return null;
        });

        dialog.showAndWait().ifPresent(payload -> {
            ApiClient.getInstance().postAsync("/warnings", payload, new TypeReference<Map<String, Object>>() {})
                    .thenAccept(res -> {
                        Platform.runLater(() -> {
                            AlertHelper.showInfo("Warning Issued", "Disciplinary warning recorded.");
                            loadWarnings();
                        });
                    }).exceptionally(ex -> {
                        Platform.runLater(() -> AlertHelper.showError("Failed", ex.getMessage()));
                        return null;
                    });
        });
    }

    private void showUpdateStatusDialog(WarningDto warning) {
        Dialog<Map<String, String>> dialog = new Dialog<>();
        dialog.setTitle("Update Warning Status");
        dialog.setHeaderText("Warning: " + warning.getTitle());

        ButtonType updateType = new ButtonType("Update Status", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(updateType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(20));

        ComboBox<String> newStatus = new ComboBox<>();
        newStatus.getItems().addAll("OPEN", "ACKNOWLEDGED", "RESOLVED", "DISMISSED");
        newStatus.setValue(warning.getStatus());

        TextArea notesArea = new TextArea();
        notesArea.setPromptText("Enter resolution notes...");
        notesArea.setPrefRowCount(3);

        grid.add(new Label("New Status:"), 0, 0); grid.add(newStatus, 1, 0);
        grid.add(new Label("Notes:"), 0, 1); grid.add(notesArea, 1, 1);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn == updateType) {
                return Map.of("status", newStatus.getValue(), "notes", notesArea.getText().trim());
            }
            return null;
        });

        dialog.showAndWait().ifPresent(payload -> {
            ApiClient.getInstance().putAsync("/warnings/" + warning.getId() + "/status", payload, new TypeReference<Map<String, Object>>() {})
                    .thenAccept(res -> {
                        Platform.runLater(() -> {
                            AlertHelper.showInfo("Updated", "Warning status updated.");
                            loadWarnings();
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
