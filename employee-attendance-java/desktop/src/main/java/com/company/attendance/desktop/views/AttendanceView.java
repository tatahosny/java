package com.company.attendance.desktop.views;

import com.company.attendance.desktop.api.ApiClient;
import com.company.attendance.desktop.model.AttendanceRecordDto;
import com.company.attendance.desktop.util.AlertHelper;
import com.fasterxml.jackson.core.type.TypeReference;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public class AttendanceView {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            .withZone(ZoneId.systemDefault());

    private final VBox root;
    private final TableView<AttendanceRecordDto> recordsTable = new TableView<>();
    private final DatePicker startDatePicker = new DatePicker(LocalDate.now().minusDays(7));
    private final DatePicker endDatePicker = new DatePicker(LocalDate.now());
    private final ComboBox<String> statusFilter = new ComboBox<>();
    private final TextField searchField = new TextField();
    private List<AttendanceRecordDto> allRecords = List.of();

    public AttendanceView() {
        root = new VBox(20);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #0B0F19;");

        // Header
        HBox topBar = new HBox(16);
        topBar.setAlignment(Pos.CENTER_LEFT);

        VBox titleBox = new VBox(4);
        Label title = new Label("سجلات الحضور والغياب");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("متابعة سجل الحضور والانصراف والتأخير والتصحيح اليدوي");
        subtitle.getStyleClass().add("page-subtitle");
        titleBox.getChildren().addAll(title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button correctBtn = new Button("✎ تصحيح يدوي");
        correctBtn.getStyleClass().add("btn-primary");
        correctBtn.setOnAction(e -> {
            AttendanceRecordDto selected = recordsTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                AlertHelper.showError("تنبيه", "يرجى تحديد سجل حضور للتصحيح.");
                return;
            }
            showCorrectionDialog(selected);
        });

        Button deleteBtn = new Button("🗑 حذف السجل");
        deleteBtn.getStyleClass().add("btn-danger");
        deleteBtn.setOnAction(e -> {
            AttendanceRecordDto selected = recordsTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                AlertHelper.showError("تنبيه", "يرجى تحديد سجل حضور للحذف.");
                return;
            }
            deleteSelectedRecord(selected);
        });

        topBar.getChildren().addAll(titleBox, spacer, correctBtn, deleteBtn);

        // Filter Bar
        HBox filterBar = new HBox(12);
        filterBar.setAlignment(Pos.CENTER_LEFT);
        filterBar.getStyleClass().add("card");
        filterBar.setStyle("-fx-padding: 12px 16px;");

        searchField.setPromptText("بحث باسم الموظف أو الكود...");
        searchField.setPrefWidth(200);
        searchField.textProperty().addListener((obs, o, n) -> applySearchFilter());

        statusFilter.getItems().addAll("ALL", "PRESENT", "LATE", "ABSENT", "EARLY_DEPARTURE", "APPROVED_LEAVE");
        statusFilter.getSelectionModel().selectFirst();

        Button searchBtn = new Button("تطبيق الفلتر");
        searchBtn.getStyleClass().add("btn-secondary");
        searchBtn.setOnAction(e -> loadRecords());

        filterBar.getChildren().addAll(
                new Label("من:"), startDatePicker,
                new Label("إلى:"), endDatePicker,
                new Label("الحالة:"), statusFilter,
                searchField,
                searchBtn
        );

        recordsTable.setPlaceholder(new Label("لا توجد سجلات حضور أو غياب في هذه الفترة"));
        setupTable();
        VBox.setVgrow(recordsTable, Priority.ALWAYS);

        root.getChildren().addAll(topBar, filterBar, recordsTable);

        loadRecords();
    }

    private void setupTable() {
        TableColumn<AttendanceRecordDto, String> dateCol = new TableColumn<>("التاريخ");
        dateCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getAttendanceDate() != null ? d.getValue().getAttendanceDate().toString() : ""));
        dateCol.setPrefWidth(100);

        TableColumn<AttendanceRecordDto, String> codeCol = new TableColumn<>("الكود");
        codeCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getEmployee() != null ? d.getValue().getEmployee().getEmployeeCode() : ""));
        codeCol.setPrefWidth(90);

        TableColumn<AttendanceRecordDto, String> nameCol = new TableColumn<>("اسم الموظف");
        nameCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getEmployee() != null ? d.getValue().getEmployee().getFullName() : ""));
        nameCol.setPrefWidth(170);

        TableColumn<AttendanceRecordDto, String> inCol = new TableColumn<>("الدخول (التاريخ والساعة)");
        inCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getCheckInTime() != null ? DT_FMT.format(d.getValue().getCheckInTime()) : "-"));
        inCol.setPrefWidth(165);

        TableColumn<AttendanceRecordDto, String> outCol = new TableColumn<>("الخروج (التاريخ والساعة)");
        outCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getCheckOutTime() != null ? DT_FMT.format(d.getValue().getCheckOutTime()) : "-"));
        outCol.setPrefWidth(165);

        TableColumn<AttendanceRecordDto, String> lateCol = new TableColumn<>("التأخير (د)");
        lateCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getLateMinutes() > 0 ? String.valueOf(d.getValue().getLateMinutes()) : "-"));
        lateCol.setPrefWidth(85);

        TableColumn<AttendanceRecordDto, String> earlyCol = new TableColumn<>("خروج مبكر (د)");
        earlyCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEarlyDepartureMinutes() > 0 ? String.valueOf(d.getValue().getEarlyDepartureMinutes()) : "-"));
        earlyCol.setPrefWidth(100);

        TableColumn<AttendanceRecordDto, String> statusCol = new TableColumn<>("الحالة");
        statusCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus()));
        statusCol.setPrefWidth(120);

        TableColumn<AttendanceRecordDto, String> correctedCol = new TableColumn<>("معدّل");
        correctedCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().isManuallyCorrected() ? "نعم" : "لا"));
        correctedCol.setPrefWidth(70);

        recordsTable.getColumns().addAll(List.of(dateCol, codeCol, nameCol, inCol, outCol, lateCol, earlyCol, statusCol, correctedCol));
    }

    public void loadRecords() {
        String url = String.format("/attendance?startDate=%s&endDate=%s&size=200",
                startDatePicker.getValue(), endDatePicker.getValue());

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
                            allRecords = ApiClient.getInstance().getObjectMapper().convertValue(
                                    content, new TypeReference<List<AttendanceRecordDto>>() {});
                            Platform.runLater(this::applySearchFilter);
                        }
                    }
                }).exceptionally(ex -> null);
    }

    private void applySearchFilter() {
        String q = searchField.getText() != null ? searchField.getText().trim().toLowerCase() : "";
        if (q.isEmpty()) {
            recordsTable.getItems().setAll(allRecords);
            return;
        }
        recordsTable.getItems().setAll(allRecords.stream().filter(r ->
                r.getEmployee() != null && (
                        (r.getEmployee().getFullName() != null && r.getEmployee().getFullName().toLowerCase().contains(q)) ||
                        (r.getEmployee().getEmployeeCode() != null && r.getEmployee().getEmployeeCode().toLowerCase().contains(q))
                )).toList());
    }

    private void showCorrectionDialog(AttendanceRecordDto record) {
        Dialog<Map<String, Object>> dialog = new Dialog<>();
        dialog.setTitle("Manual Attendance Correction");
        dialog.setHeaderText("Correct record for " + (record.getEmployee() != null ? record.getEmployee().getFullName() : "") + " on " + record.getAttendanceDate());

        ButtonType saveBtnType = new ButtonType("Apply Correction", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtnType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(20));

        ComboBox<String> newStatus = new ComboBox<>();
        newStatus.getItems().addAll("PRESENT", "LATE", "ABSENT", "EARLY_DEPARTURE", "APPROVED_LEAVE");
        newStatus.setValue(record.getStatus());

        TextArea reasonArea = new TextArea();
        reasonArea.setPromptText("Enter mandatory reason for this correction (audited)...");
        reasonArea.setPrefRowCount(3);

        grid.add(new Label("Status:"), 0, 0); grid.add(newStatus, 1, 0);
        grid.add(new Label("Reason:"), 0, 1); grid.add(reasonArea, 1, 1);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn == saveBtnType) {
                if (reasonArea.getText().trim().isEmpty()) {
                    AlertHelper.showError("Validation Error", "Correction reason is mandatory.");
                    return null;
                }
                return Map.of(
                        "status", newStatus.getValue(),
                        "reason", reasonArea.getText().trim()
                );
            }
            return null;
        });

        dialog.showAndWait().ifPresent(payload -> {
            ApiClient.getInstance().putAsync("/attendance/" + record.getId() + "/correct", payload, new TypeReference<Map<String, Object>>() {})
                    .thenAccept(res -> {
                        Platform.runLater(() -> {
                            AlertHelper.showInfo("Success", "Attendance record corrected.");
                            loadRecords();
                        });
                    }).exceptionally(ex -> {
                        Platform.runLater(() -> AlertHelper.showError("Correction Failed", ex.getMessage()));
                        return null;
                    });
        });
    }

    private void deleteSelectedRecord(AttendanceRecordDto record) {
        String empName = record.getEmployee() != null ? record.getEmployee().getFullName() : "";
        if (!AlertHelper.showConfirm("حذف سجل الحضور",
                "هل أنت متأكد من حذف سجل حضور " + empName + " بتاريخ " + record.getAttendanceDate() + "؟")) {
            return;
        }
        ApiClient.getInstance().deleteAsync("/attendance/" + record.getId(), new TypeReference<Map<String, Object>>() {})
                .thenAccept(res -> Platform.runLater(() -> {
                    AlertHelper.showInfo("تم الحذف", "تم حذف سجل الحضور بنجاح.");
                    loadRecords();
                }))
                .exceptionally(ex -> {
                    Platform.runLater(() -> AlertHelper.showError("فشل الحذف", ex.getMessage()));
                    return null;
                });
    }

    public Parent getView() {
        return root;
    }
}
