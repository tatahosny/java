package com.company.attendance.desktop.views;

import com.company.attendance.desktop.api.ApiClient;
import com.company.attendance.desktop.model.LeaveRequestDto;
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

public class LeavesView {

    private final VBox root;
    private final TableView<LeaveRequestDto> leavesTable = new TableView<>();
    private final ComboBox<String> statusFilter = new ComboBox<>();

    public LeavesView() {
        root = new VBox(20);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #0B0F19;");

        // Header
        HBox topBar = new HBox(16);
        topBar.setAlignment(Pos.CENTER_LEFT);

        VBox titleBox = new VBox(4);
        Label title = new Label("إدارة طلبات الإجازات والخروج");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("مراجعة طلبات الإجازات والأذونات والموافقة عليها أو رفضها");
        subtitle.getStyleClass().add("page-subtitle");
        titleBox.getChildren().addAll(title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button reviewBtn = new Button("✓ مراجعة الطلب");
        reviewBtn.getStyleClass().add("btn-primary");
        reviewBtn.setOnAction(e -> {
            LeaveRequestDto selected = leavesTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                AlertHelper.showError("Selection Required", "Please select a leave request to review.");
                return;
            }
            showReviewDialog(selected);
        });

        topBar.getChildren().addAll(titleBox, spacer, reviewBtn);

        // Filter Bar
        HBox filterBar = new HBox(12);
        filterBar.setAlignment(Pos.CENTER_LEFT);
        filterBar.getStyleClass().add("card");
        filterBar.setStyle("-fx-padding: 12px 16px;");

        statusFilter.getItems().addAll("ALL", "PENDING", "APPROVED", "REJECTED");
        statusFilter.getSelectionModel().selectFirst();
        statusFilter.setOnAction(e -> loadLeaves());

        Button refreshBtn = new Button("↻ تحديث");
        refreshBtn.getStyleClass().add("btn-secondary");
        refreshBtn.setOnAction(e -> loadLeaves());

        filterBar.getChildren().addAll(new Label("فلتر الحالة:"), statusFilter, refreshBtn);

        leavesTable.setPlaceholder(new Label("لا توجد طلبات إجازة أو خروج حالياً"));
        setupTable();
        VBox.setVgrow(leavesTable, Priority.ALWAYS);

        root.getChildren().addAll(topBar, filterBar, leavesTable);

        loadLeaves();
    }

    private void setupTable() {
        TableColumn<LeaveRequestDto, String> empCol = new TableColumn<>("EMPLOYEE");
        empCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getEmployee() != null ? d.getValue().getEmployee().getFullName() : "-"));
        empCol.setPrefWidth(180);

        TableColumn<LeaveRequestDto, String> typeCol = new TableColumn<>("LEAVE TYPE");
        typeCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getLeaveType() != null ? d.getValue().getLeaveType().getName() : "-"));
        typeCol.setPrefWidth(140);

        TableColumn<LeaveRequestDto, String> startCol = new TableColumn<>("START DATE");
        startCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getStartDate() != null ? d.getValue().getStartDate().toString() : ""));
        startCol.setPrefWidth(110);

        TableColumn<LeaveRequestDto, String> endCol = new TableColumn<>("END DATE");
        endCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getEndDate() != null ? d.getValue().getEndDate().toString() : ""));
        endCol.setPrefWidth(110);

        TableColumn<LeaveRequestDto, String> daysCol = new TableColumn<>("DAYS");
        daysCol.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().getTotalDays())));
        daysCol.setPrefWidth(70);

        TableColumn<LeaveRequestDto, String> statusCol = new TableColumn<>("STATUS");
        statusCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getStatus()));
        statusCol.setPrefWidth(110);

        TableColumn<LeaveRequestDto, String> reasonCol = new TableColumn<>("REASON");
        reasonCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getReason()));
        reasonCol.setPrefWidth(220);

        TableColumn<LeaveRequestDto, String> commentCol = new TableColumn<>("REVIEWER COMMENT");
        commentCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getReviewerComment() != null ? d.getValue().getReviewerComment() : "-"));
        commentCol.setPrefWidth(180);

        leavesTable.getColumns().addAll(List.of(empCol, typeCol, startCol, endCol, daysCol, statusCol, reasonCol, commentCol));
    }

    public void loadLeaves() {
        String url = "/leaves?size=100";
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
                            List<LeaveRequestDto> list = ApiClient.getInstance().getObjectMapper().convertValue(
                                    content, new TypeReference<List<LeaveRequestDto>>() {});
                            Platform.runLater(() -> leavesTable.getItems().setAll(list));
                        }
                    }
                }).exceptionally(ex -> null);
    }

    private void showReviewDialog(LeaveRequestDto req) {
        Dialog<Map<String, String>> dialog = new Dialog<>();
        dialog.setTitle("Review Leave Request");
        dialog.setHeaderText("Employee: " + (req.getEmployee() != null ? req.getEmployee().getFullName() : "") +
                "\nDates: " + req.getStartDate() + " to " + req.getEndDate() + " (" + req.getTotalDays() + " days)");

        ButtonType approveType = new ButtonType("Approve Leave", ButtonBar.ButtonData.YES);
        ButtonType rejectType = new ButtonType("Reject Leave", ButtonBar.ButtonData.NO);
        dialog.getDialogPane().getButtonTypes().addAll(approveType, rejectType, ButtonType.CANCEL);

        VBox content = new VBox(12);
        content.setPadding(new Insets(16));

        Label reasonLabel = new Label("Employee Reason: " + req.getReason());
        reasonLabel.setStyle("-fx-text-fill: #E5E7EB; -fx-font-style: italic;");

        TextArea commentArea = new TextArea();
        commentArea.setPromptText("Enter review comments (optional for approve, recommended for reject)...");
        commentArea.setPrefRowCount(3);

        content.getChildren().addAll(reasonLabel, new Label("Reviewer Comment:"), commentArea);
        dialog.getDialogPane().setContent(content);

        dialog.setResultConverter(btn -> {
            if (btn == approveType) {
                return Map.of("decision", "APPROVED", "comment", commentArea.getText().trim());
            } else if (btn == rejectType) {
                return Map.of("decision", "REJECTED", "comment", commentArea.getText().trim());
            }
            return null;
        });

        dialog.showAndWait().ifPresent(payload -> {
            ApiClient.getInstance().postAsync("/leaves/" + req.getId() + "/review", payload, new TypeReference<Map<String, Object>>() {})
                    .thenAccept(res -> {
                        Platform.runLater(() -> {
                            AlertHelper.showInfo("Decision Submitted", "Leave request has been " + payload.get("decision"));
                            loadLeaves();
                        });
                    }).exceptionally(ex -> {
                        Platform.runLater(() -> AlertHelper.showError("Review Failed", ex.getMessage()));
                        return null;
                    });
        });
    }

    public Parent getView() {
        return root;
    }
}
