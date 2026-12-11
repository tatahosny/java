package com.company.attendance.desktop.views;

import com.company.attendance.desktop.DesktopApplication;
import com.company.attendance.desktop.api.ApiClient;
import com.company.attendance.desktop.util.AlertHelper;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.FileOutputStream;
import java.time.LocalDate;

public class ReportsView {

    private final VBox root;
    private final DatePicker startDatePicker = new DatePicker(LocalDate.now().withDayOfMonth(1));
    private final DatePicker endDatePicker = new DatePicker(LocalDate.now());

    public ReportsView() {
        root = new VBox(24);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #0B0F19;");

        // Top Header
        VBox titleBox = new VBox(4);
        Label title = new Label("Workforce Reports & Analytics Export");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Generate official attendance auditing reports and export data for payroll / archiving");
        subtitle.getStyleClass().add("page-subtitle");
        titleBox.getChildren().addAll(title, subtitle);

        // Export Card
        VBox exportCard = new VBox(20);
        exportCard.getStyleClass().add("card");
        exportCard.setMaxWidth(650);

        Label exportCardTitle = new Label("Export Attendance Report to CSV / Excel");
        exportCardTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #FFFFFF;");

        Label exportDesc = new Label("The exported CSV contains verified check-in, check-out, minutes worked, late delays, and early departure penalties per employee for the selected period.");
        exportDesc.setWrapText(true);
        exportDesc.setStyle("-fx-text-fill: #9CA3AF; -fx-font-size: 13px;");

        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(16);

        grid.add(new Label("Report Start Date:"), 0, 0);
        grid.add(startDatePicker, 1, 0);

        grid.add(new Label("Report End Date:"), 0, 1);
        grid.add(endDatePicker, 1, 1);

        Button exportBtn = new Button("📥 Download CSV Report");
        exportBtn.getStyleClass().add("btn-primary");
        exportBtn.setStyle("-fx-padding: 12px 24px; -fx-font-size: 14px;");
        exportBtn.setOnAction(e -> handleExportCsv());

        exportCard.getChildren().addAll(exportCardTitle, exportDesc, grid, exportBtn);

        root.getChildren().addAll(titleBox, exportCard);
    }

    private void handleExportCsv() {
        LocalDate start = startDatePicker.getValue();
        LocalDate end = endDatePicker.getValue();

        if (start == null || end == null || end.isBefore(start)) {
            AlertHelper.showError("Validation Error", "Please specify a valid start and end date range.");
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save Attendance Report");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Spreadsheet (*.csv)", "*.csv"));
        fileChooser.setInitialFileName(String.format("attendance-report-%s-to-%s.csv", start, end));

        File targetFile = fileChooser.showSaveDialog(DesktopApplication.getPrimaryStage());
        if (targetFile == null) {
            return;
        }

        String url = String.format("/reports/export/csv?startDate=%s&endDate=%s", start, end);

        ApiClient.getInstance().downloadBytesAsync(url)
                .thenAccept(bytes -> {
                    try (FileOutputStream fos = new FileOutputStream(targetFile)) {
                        fos.write(bytes);
                        Platform.runLater(() -> AlertHelper.showInfo("Export Complete",
                                "Report saved successfully to:\n" + targetFile.getAbsolutePath()));
                    } catch (Exception ex) {
                        Platform.runLater(() -> AlertHelper.showError("Save Error", ex.getMessage()));
                    }
                })
                .exceptionally(ex -> {
                    Platform.runLater(() -> AlertHelper.showError("Download Failed", ex.getMessage()));
                    return null;
                });
    }

    public Parent getView() {
        return root;
    }
}
