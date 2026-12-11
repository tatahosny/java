package com.company.attendance.desktop.views;

import com.company.attendance.desktop.api.ApiClient;
import com.company.attendance.desktop.model.DepartmentDto;
import com.company.attendance.desktop.model.EmployeeDto;
import com.company.attendance.desktop.model.JobTitleDto;
import com.company.attendance.desktop.model.PermissionDto;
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
import java.util.*;

public class EmployeesView {

    private final VBox root;
    private final TableView<EmployeeDto> employeeTable = new TableView<>();
    private final TextField searchField = new TextField();
    private final ComboBox<DepartmentDto> deptFilter = new ComboBox<>();
    private List<EmployeeDto> allEmployees = new ArrayList<>();

    public EmployeesView() {
        root = new VBox(20);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #0B0F19;");

        // Header & Actions
        HBox topBar = new HBox(16);
        topBar.setAlignment(Pos.CENTER_LEFT);

        VBox titleBox = new VBox(4);
        Label title = new Label("Employee Directory");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("Manage personnel records, departments, and granular system permissions");
        subtitle.getStyleClass().add("page-subtitle");
        titleBox.getChildren().addAll(title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button addEmpBtn = new Button("+ Add New Employee");
        addEmpBtn.getStyleClass().add("btn-primary");
        addEmpBtn.setOnAction(e -> showAddEmployeeDialog());

        topBar.getChildren().addAll(titleBox, spacer, addEmpBtn);

        // Filter Bar
        HBox filterBar = new HBox(12);
        filterBar.setAlignment(Pos.CENTER_LEFT);
        filterBar.getStyleClass().add("card");
        filterBar.setStyle("-fx-padding: 12px 16px;");

        searchField.setPromptText("Search by employee name or code...");
        searchField.setPrefWidth(300);
        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilters());

        DepartmentDto allDept = new DepartmentDto();
        allDept.setName("All Departments");
        deptFilter.getItems().add(allDept);
        deptFilter.getSelectionModel().selectFirst();
        deptFilter.setPrefWidth(200);
        deptFilter.setOnAction(e -> applyFilters());

        Button permBtn = new Button("🛡 Manage Permissions");
        permBtn.getStyleClass().add("btn-secondary");
        permBtn.setOnAction(e -> {
            EmployeeDto selected = employeeTable.getSelectionModel().getSelectedItem();
            if (selected == null) {
                AlertHelper.showError("Selection Required", "Please select an employee to manage their permissions.");
                return;
            }
            showPermissionsDialog(selected);
        });

        Region filterSpacer = new Region();
        HBox.setHgrow(filterSpacer, Priority.ALWAYS);

        Button refreshBtn = new Button("↻ Refresh");
        refreshBtn.getStyleClass().add("btn-secondary");
        refreshBtn.setOnAction(e -> loadEmployees());

        filterBar.getChildren().addAll(new Label("Search:"), searchField, new Label("Department:"), deptFilter, filterSpacer, permBtn, refreshBtn);

        // Employee Table
        setupTable();
        VBox.setVgrow(employeeTable, Priority.ALWAYS);

        root.getChildren().addAll(topBar, filterBar, employeeTable);

        loadDepartments();
        loadEmployees();
    }

    private void setupTable() {
        TableColumn<EmployeeDto, String> codeCol = new TableColumn<>("EMP CODE");
        codeCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEmployeeCode()));
        codeCol.setPrefWidth(120);

        TableColumn<EmployeeDto, String> nameCol = new TableColumn<>("FULL NAME");
        nameCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getFullName()));
        nameCol.setPrefWidth(220);

        TableColumn<EmployeeDto, String> emailCol = new TableColumn<>("EMAIL");
        emailCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getEmail() != null ? d.getValue().getEmail() : "-"));
        emailCol.setPrefWidth(200);

        TableColumn<EmployeeDto, String> phoneCol = new TableColumn<>("PHONE");
        phoneCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getPhone() != null ? d.getValue().getPhone() : "-"));
        phoneCol.setPrefWidth(140);

        TableColumn<EmployeeDto, String> deptCol = new TableColumn<>("DEPARTMENT");
        deptCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getDepartment() != null ? d.getValue().getDepartment().getName() : "-"));
        deptCol.setPrefWidth(160);

        TableColumn<EmployeeDto, String> titleCol = new TableColumn<>("JOB TITLE");
        titleCol.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getJobTitle() != null ? d.getValue().getJobTitle().getName() : "-"));
        titleCol.setPrefWidth(160);

        TableColumn<EmployeeDto, String> allowanceCol = new TableColumn<>("MONTHLY ALLOWANCE");
        allowanceCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getMonthlyAbsenceAllowance() + " days"));
        allowanceCol.setPrefWidth(160);

        TableColumn<EmployeeDto, String> statusCol = new TableColumn<>("STATUS");
        statusCol.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().isActive() ? "ACTIVE" : "INACTIVE"));
        statusCol.setPrefWidth(100);

        employeeTable.getColumns().addAll(List.of(codeCol, nameCol, emailCol, phoneCol, deptCol, titleCol, allowanceCol, statusCol));
    }

    private void loadDepartments() {
        ApiClient.getInstance().getAsync("/employees/departments", new TypeReference<Map<String, Object>>() {})
                .thenAccept(res -> {
                    if (res != null && res.containsKey("data")) {
                        @SuppressWarnings("unchecked")
                        List<Map<String, Object>> data = (List<Map<String, Object>>) res.get("data");
                        List<DepartmentDto> list = ApiClient.getInstance().getObjectMapper().convertValue(
                                data, new TypeReference<List<DepartmentDto>>() {});
                        Platform.runLater(() -> {
                            deptFilter.getItems().setAll(list);
                            DepartmentDto all = new DepartmentDto();
                            all.setName("All Departments");
                            deptFilter.getItems().add(0, all);
                            deptFilter.getSelectionModel().selectFirst();
                        });
                    }
                }).exceptionally(ex -> null);
    }

    public void loadEmployees() {
        ApiClient.getInstance().getAsync("/employees?size=500", new TypeReference<Map<String, Object>>() {})
                .thenAccept(res -> {
                    if (res != null && res.containsKey("data")) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> data = (Map<String, Object>) res.get("data");
                        @SuppressWarnings("unchecked")
                        List<Map<String, Object>> content = (List<Map<String, Object>>) data.get("content");
                        if (content != null) {
                            allEmployees = ApiClient.getInstance().getObjectMapper().convertValue(
                                    content, new TypeReference<List<EmployeeDto>>() {});
                            Platform.runLater(this::applyFilters);
                        }
                    }
                }).exceptionally(ex -> null);
    }

    private void applyFilters() {
        String query = searchField.getText().trim().toLowerCase();
        DepartmentDto selectedDept = deptFilter.getSelectionModel().getSelectedItem();

        List<EmployeeDto> filtered = allEmployees.stream().filter(emp -> {
            boolean matchesQuery = query.isEmpty() ||
                    emp.getFullName().toLowerCase().contains(query) ||
                    emp.getEmployeeCode().toLowerCase().contains(query);

            boolean matchesDept = selectedDept == null || selectedDept.getId() == null ||
                    (emp.getDepartment() != null && selectedDept.getId().equals(emp.getDepartment().getId()));

            return matchesQuery && matchesDept;
        }).toList();

        employeeTable.getItems().setAll(filtered);
    }

    private void showAddEmployeeDialog() {
        Dialog<Map<String, Object>> dialog = new Dialog<>();
        dialog.setTitle("Add New Employee");
        dialog.setHeaderText("Register new employee and create portal credentials.");

        ButtonType saveBtnType = new ButtonType("Save Employee", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtnType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(20));

        TextField codeField = new TextField("EMP" + (int)(Math.random() * 9000 + 1000));
        TextField nameField = new TextField();
        TextField emailField = new TextField();
        TextField phoneField = new TextField();
        TextField usernameField = new TextField();
        PasswordField passwordField = new PasswordField();
        passwordField.setText("Emp@123456");
        DatePicker hireDatePicker = new DatePicker(LocalDate.now());

        grid.add(new Label("Employee Code:"), 0, 0); grid.add(codeField, 1, 0);
        grid.add(new Label("Full Name:"), 0, 1); grid.add(nameField, 1, 1);
        grid.add(new Label("Email:"), 0, 2); grid.add(emailField, 1, 2);
        grid.add(new Label("Phone:"), 0, 3); grid.add(phoneField, 1, 3);
        grid.add(new Label("Hire Date:"), 0, 4); grid.add(hireDatePicker, 1, 4);
        grid.add(new Label("Login Username:"), 0, 5); grid.add(usernameField, 1, 5);
        grid.add(new Label("Initial Password:"), 0, 6); grid.add(passwordField, 1, 6);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn == saveBtnType) {
                String fullName = nameField.getText() != null ? nameField.getText().trim() : "";
                String username = usernameField.getText() != null ? usernameField.getText().trim() : "";
                String password = passwordField.getText() != null ? passwordField.getText() : "";
                if (fullName.isEmpty() || username.isEmpty() || password.length() < 8) {
                    AlertHelper.showError("Validation Error", "Full Name, Username, and Password (min 8 chars) are required.");
                    return null;
                }
                Map<String, Object> payload = new HashMap<>();
                payload.put("fullName", fullName);
                payload.put("username", username);
                payload.put("password", password);
                if (emailField.getText() != null && !emailField.getText().trim().isEmpty()) {
                    payload.put("email", emailField.getText().trim());
                }
                if (phoneField.getText() != null && !phoneField.getText().trim().isEmpty()) {
                    payload.put("phone", phoneField.getText().trim());
                }
                if (hireDatePicker.getValue() != null) {
                    payload.put("hireDate", hireDatePicker.getValue().toString());
                }
                return payload;
            }
            return null;
        });

        dialog.showAndWait().ifPresent(payload -> {
            ApiClient.getInstance().postAsync("/employees", payload, new TypeReference<Map<String, Object>>() {})
                    .thenAccept(res -> {
                        Platform.runLater(() -> {
                            AlertHelper.showInfo("Success", "Employee registered successfully.");
                            loadEmployees();
                        });
                    }).exceptionally(ex -> {
                        Platform.runLater(() -> AlertHelper.showError("Creation Failed", ex.getMessage()));
                        return null;
                    });
        });
    }

    private void showPermissionsDialog(EmployeeDto employee) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Unified Permissions: " + employee.getFullName());
        dialog.setHeaderText("Assign or revoke individual permissions without fixed roles.");

        ButtonType saveBtnType = new ButtonType("Save Permissions", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtnType, ButtonType.CANCEL);

        VBox content = new VBox(16);
        content.setPrefWidth(550);
        content.setPrefHeight(450);

        ScrollPane scrollPane = new ScrollPane();
        scrollPane.setFitToWidth(true);
        VBox permList = new VBox(12);
        permList.setPadding(new Insets(12));

        Map<String, CheckBox> checkBoxes = new HashMap<>();

        // Fetch all permissions & current permissions
        ApiClient.getInstance().getAsync("/permissions", new TypeReference<Map<String, Object>>() {})
                .thenAccept(res -> {
                    if (res != null && res.containsKey("data")) {
                        @SuppressWarnings("unchecked")
                        List<Map<String, Object>> list = (List<Map<String, Object>>) res.get("data");
                        List<PermissionDto> allPerms = ApiClient.getInstance().getObjectMapper().convertValue(
                                list, new TypeReference<List<PermissionDto>>() {});

                        Platform.runLater(() -> {
                            Map<String, List<PermissionDto>> grouped = new TreeMap<>();
                            for (PermissionDto p : allPerms) {
                                grouped.computeIfAbsent(p.getCategory(), k -> new ArrayList<>()).add(p);
                            }

                            for (Map.Entry<String, List<PermissionDto>> entry : grouped.entrySet()) {
                                Label catHeader = new Label(entry.getKey().toUpperCase());
                                catHeader.setStyle("-fx-font-weight: bold; -fx-text-fill: #818CF8; -fx-padding: 8px 0 4px 0;");
                                permList.getChildren().add(catHeader);

                                for (PermissionDto p : entry.getValue()) {
                                    CheckBox cb = new CheckBox(p.getName() + " - " + p.getDescription());
                                    cb.setStyle("-fx-text-fill: #E5E7EB; -fx-padding: 2px 0;");
                                    checkBoxes.put(p.getName(), cb);
                                    permList.getChildren().add(cb);
                                }
                            }
                        });
                    }
                });

        scrollPane.setContent(permList);
        content.getChildren().add(scrollPane);
        dialog.getDialogPane().setContent(content);

        dialog.showAndWait();
    }

    public Parent getView() {
        return root;
    }
}
