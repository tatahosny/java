package com.company.attendance.desktop.views;

import com.company.attendance.desktop.api.ApiClient;
import com.company.attendance.desktop.model.AttendanceRecordDto;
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

public class DashboardView {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss")
            .withZone(ZoneId.systemDefault());

    private final VBox root;
    private final Label totalEmpVal = new Label("0");
    private final Label presentVal = new Label("0");
    private final Label lateVal = new Label("0");
    private final Label absentVal = new Label("0");
    private final Label leaveVal = new Label("0");
    private final Label rateVal = new Label("0%");
    private final ProgressBar rateProgress = new ProgressBar(0.0);

    private final TableView<AttendanceRecordDto> recentTable = new TableView<>();
    private final MainShellView shellView;

    public DashboardView(MainShellView shellView) {
        this.shellView = shellView;
        root = new VBox(20);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #070B14;");

        // Top Header with Quick Actions
        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);

        VBox titleBox = new VBox(4);
        HBox titleRow = new HBox(10);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("Command Center");
        title.getStyleClass().add("page-title");
        Label livePill = new Label("● LIVE  •  " + LocalDate.now());
        livePill.setStyle("-fx-background-color: rgba(16, 185, 129, 0.15); -fx-text-fill: #34D399; "
                + "-fx-padding: 3px 10px; -fx-background-radius: 20px; -fx-font-size: 11px; -fx-font-weight: bold;");
        titleRow.getChildren().addAll(title, livePill);

        Label subtitle = new Label("Real-time workforce attendance overview, KPIs, and quick operations");
        subtitle.getStyleClass().add("page-subtitle");
        titleBox.getChildren().addAll(titleRow, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button quickEmpBtn = new Button("+ Add Employee");
        quickEmpBtn.getStyleClass().add("btn-secondary");
        quickEmpBtn.setOnAction(e -> shellView.navigateTo("EMPLOYEES"));

        Button quickQrBtn = new Button("⚡ Open QR Kiosk");
        quickQrBtn.getStyleClass().add("btn-primary");
        quickQrBtn.setOnAction(e -> shellView.navigateTo("SESSION"));

        Button refreshBtn = new Button("↻ Refresh");
        refreshBtn.getStyleClass().add("btn-secondary");
        refreshBtn.setOnAction(e -> loadData());

        header.getChildren().addAll(titleBox, spacer, quickEmpBtn, quickQrBtn, refreshBtn);

        // 3x2 KPI Stats Grid (spacious & balanced)
        GridPane statsGrid = new GridPane();
        statsGrid.setHgap(16);
        statsGrid.setVgap(14);

        statsGrid.add(createStatCard("TOTAL WORKFORCE", "Active registered staff", "👥", totalEmpVal, "#22D3EE"), 0, 0);
        statsGrid.add(createStatCard("PRESENT TODAY", "On-time check-ins", "✅", presentVal, "#10B981"), 1, 0);
        statsGrid.add(createStatCard("LATE ARRIVALS", "Beyond grace window", "⏰", lateVal, "#F59E0B"), 2, 0);
        statsGrid.add(createStatCard("ABSENT TODAY", "No check-in recorded", "🚫", absentVal, "#EF4444"), 0, 1);
        statsGrid.add(createStatCard("APPROVED LEAVES", "Scheduled time-off", "🌴", leaveVal, "#38BDF8"), 1, 1);
        statsGrid.add(createRateCard(), 2, 1);

        for (int i = 0; i < 3; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(100.0 / 3.0);
            statsGrid.getColumnConstraints().add(cc);
        }

        // Quick Navigation Strip + QR Kiosk Banner
        HBox banner = new HBox(16);
        banner.setAlignment(Pos.CENTER_LEFT);
        banner.getStyleClass().add("card");
        banner.setStyle("-fx-background-color: linear-gradient(to right, #0E2A38, #0F172A); "
                + "-fx-border-color: rgba(6, 182, 212, 0.45); -fx-padding: 18px 22px;");

        VBox bannerText = new VBox(4);
        Label bannerTitle = new Label("Live Dynamic QR Attendance Kiosk");
        bannerTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #FFFFFF;");
        Label bannerDesc = new Label("Launch a rotating 15-second cryptographic QR session for mobile employee check-in.");
        bannerDesc.setStyle("-fx-font-size: 12px; -fx-text-fill: #94A3B8;");
        bannerText.getChildren().addAll(bannerTitle, bannerDesc);

        Region bannerSpacer = new Region();
        HBox.setHgrow(bannerSpacer, Priority.ALWAYS);

        Button leavesShortcut = new Button("Leave Requests");
        leavesShortcut.getStyleClass().add("btn-secondary");
        leavesShortcut.setOnAction(e -> shellView.navigateTo("LEAVES"));

        Button reportsShortcut = new Button("Reports");
        reportsShortcut.getStyleClass().add("btn-secondary");
        reportsShortcut.setOnAction(e -> shellView.navigateTo("REPORTS"));

        Button launchSessionBtn = new Button("Launch QR Kiosk ➔");
        launchSessionBtn.getStyleClass().add("btn-primary");
        launchSessionBtn.setOnAction(e -> shellView.navigateTo("SESSION"));

        banner.getChildren().addAll(bannerText, bannerSpacer, leavesShortcut, reportsShortcut, launchSessionBtn);

        // Today's Activity Table Card
        VBox tableCard = new VBox(12);
        tableCard.getStyleClass().add("card");
        VBox.setVgrow(tableCard, Priority.ALWAYS);

        HBox tableHeader = new HBox(10);
        tableHeader.setAlignment(Pos.CENTER_LEFT);
        Label tableTitle = new Label("Today's Live Attendance Feed");
        tableTitle.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #F8FAFC;");
        Label tableHint = new Label("Latest check-ins & check-outs");
        tableHint.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748B;");
        tableHeader.getChildren().addAll(tableTitle, tableHint);

        setupTable();
        VBox.setVgrow(recentTable, Priority.ALWAYS);

        tableCard.getChildren().addAll(tableHeader, recentTable);

        root.getChildren().addAll(header, statsGrid, banner, tableCard);

        loadData();
    }

    private VBox createStatCard(String label, String hint, String icon, Label valueLabel, String accentColor) {
        VBox card = new VBox(8);
        card.getStyleClass().add("stat-card");
        card.setStyle("-fx-border-color: " + accentColor + "40; -fx-border-width: 1px 1px 1px 3px;");

        HBox topRow = new HBox();
        topRow.setAlignment(Pos.CENTER_LEFT);
        Label lbl = new Label(label);
        lbl.getStyleClass().add("stat-label");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Label iconLbl = new Label(icon);
        iconLbl.setStyle("-fx-font-size: 15px;");
        topRow.getChildren().addAll(lbl, sp, iconLbl);

        valueLabel.getStyleClass().add("stat-value");
        valueLabel.setStyle("-fx-text-fill: " + accentColor + ";");

        Label hintLbl = new Label(hint);
        hintLbl.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748B;");

        card.getChildren().addAll(topRow, valueLabel, hintLbl);
        return card;
    }

    private VBox createRateCard() {
        VBox card = new VBox(8);
        card.getStyleClass().add("stat-card");
        card.setStyle("-fx-border-color: #14B8A640; -fx-border-width: 1px 1px 1px 3px;");

        HBox topRow = new HBox();
        topRow.setAlignment(Pos.CENTER_LEFT);
        Label lbl = new Label("ATTENDANCE RATE");
        lbl.getStyleClass().add("stat-label");
        Region sp = new Region();
        HBox.setHgrow(sp, Priority.ALWAYS);
        Label iconLbl = new Label("📈");
        iconLbl.setStyle("-fx-font-size: 15px;");
        topRow.getChildren().addAll(lbl, sp, iconLbl);

        rateVal.getStyleClass().add("stat-value");
        rateVal.setStyle("-fx-text-fill: #2DD4BF;");

        rateProgress.setMaxWidth(Double.MAX_VALUE);
        rateProgress.setPrefHeight(6);
        rateProgress.setStyle("-fx-accent: #14B8A6;");

        card.getChildren().addAll(topRow, rateVal, rateProgress);
        return card;
    }

    private void setupTable() {
        TableColumn<AttendanceRecordDto, String> codeCol = new TableColumn<>("EMP CODE");
        codeCol.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().getEmployee() != null ? data.getValue().getEmployee().getEmployeeCode() : ""));
        codeCol.setPrefWidth(120);

        TableColumn<AttendanceRecordDto, String> nameCol = new TableColumn<>("EMPLOYEE NAME");
        nameCol.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().getEmployee() != null ? data.getValue().getEmployee().getFullName() : ""));
        nameCol.setPrefWidth(220);

        TableColumn<AttendanceRecordDto, String> deptCol = new TableColumn<>("DEPARTMENT");
        deptCol.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().getEmployee() != null && data.getValue().getEmployee().getDepartment() != null
                        ? data.getValue().getEmployee().getDepartment().getName() : "-"));
        deptCol.setPrefWidth(160);

        TableColumn<AttendanceRecordDto, String> inCol = new TableColumn<>("CHECK-IN");
        inCol.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().getCheckInTime() != null ? TIME_FMT.format(data.getValue().getCheckInTime()) : "-"));
        inCol.setPrefWidth(140);

        TableColumn<AttendanceRecordDto, String> outCol = new TableColumn<>("CHECK-OUT");
        outCol.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().getCheckOutTime() != null ? TIME_FMT.format(data.getValue().getCheckOutTime()) : "-"));
        outCol.setPrefWidth(140);

        TableColumn<AttendanceRecordDto, String> statusCol = new TableColumn<>("STATUS");
        statusCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getStatus()));
        statusCol.setPrefWidth(150);
        statusCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    Label badge = new Label(status);
                    if (status.contains("PRESENT")) badge.getStyleClass().add("badge-present");
                    else if (status.contains("LATE")) badge.getStyleClass().add("badge-late");
                    else if (status.contains("ABSENT")) badge.getStyleClass().add("badge-absent");
                    else badge.getStyleClass().add("badge-leave");
                    setGraphic(badge);
                }
            }
        });

        recentTable.getColumns().addAll(List.of(codeCol, nameCol, deptCol, inCol, outCol, statusCol));
    }

    public void loadData() {
        ApiClient.getInstance().getAsync("/reports/overview?date=" + LocalDate.now(), new TypeReference<Map<String, Object>>() {})
                .thenAccept(res -> {
                    if (res != null && res.containsKey("data")) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> data = (Map<String, Object>) res.get("data");
                        Platform.runLater(() -> {
                            totalEmpVal.setText(String.valueOf(data.getOrDefault("totalEmployees", 0)));
                            presentVal.setText(String.valueOf(data.getOrDefault("presentCount", 0)));
                            lateVal.setText(String.valueOf(data.getOrDefault("lateCount", 0)));
                            absentVal.setText(String.valueOf(data.getOrDefault("absentCount", 0)));
                            leaveVal.setText(String.valueOf(data.getOrDefault("onLeaveCount", 0)));
                            Object rateObj = data.getOrDefault("attendanceRate", 0);
                            rateVal.setText(rateObj + "%");
                            try {
                                double rateNum = Double.parseDouble(String.valueOf(rateObj));
                                rateProgress.setProgress(Math.max(0.0, Math.min(1.0, rateNum / 100.0)));
                            } catch (NumberFormatException ignored) {
                                rateProgress.setProgress(0.0);
                            }
                        });
                    }
                }).exceptionally(ex -> null);

        ApiClient.getInstance().getAsync("/attendance?startDate=" + LocalDate.now() + "&endDate=" + LocalDate.now() + "&size=50",
                new TypeReference<Map<String, Object>>() {})
                .thenAccept(res -> {
                    if (res != null && res.containsKey("data")) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> data = (Map<String, Object>) res.get("data");
                        @SuppressWarnings("unchecked")
                        List<Map<String, Object>> content = (List<Map<String, Object>>) data.get("content");
                        if (content != null) {
                            List<AttendanceRecordDto> list = ApiClient.getInstance().getObjectMapper().convertValue(
                                    content, new TypeReference<List<AttendanceRecordDto>>() {});
                            Platform.runLater(() -> recentTable.getItems().setAll(list));
                        }
                    }
                }).exceptionally(ex -> null);
    }

    public Parent getView() {
        return root;
    }
}
