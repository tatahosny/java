package com.company.attendance.desktop.views;

import com.company.attendance.desktop.DesktopApplication;
import com.company.attendance.desktop.api.AuthManager;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.*;
import javafx.util.Duration;

import java.util.HashMap;
import java.util.Map;

public class MainShellView {

    private final BorderPane root;
    private final StackPane contentArea;
    private final Map<String, Button> navButtons = new HashMap<>();

    private DashboardView dashboardView;
    private LiveSessionView liveSessionView;
    private EmployeesView employeesView;
    private AttendanceView attendanceView;
    private LeavesView leavesView;
    private WarningsView warningsView;
    private ReportsView reportsView;
    private SettingsView settingsView;
    private AuditLogsView auditLogsView;
    private String currentViewKey = "DASHBOARD";
    private Timeline autoRefreshTimeline;

    public MainShellView() {
        root = new BorderPane();
        root.setStyle("-fx-background-color: #0B0F19;");

        // --- SIDEBAR ---
        VBox sidebar = new VBox(8);
        sidebar.setPrefWidth(250);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPadding(new Insets(20, 14, 20, 14));

        // Brand
        HBox brandBox = new HBox(10);
        brandBox.setAlignment(Pos.CENTER_LEFT);
        brandBox.setPadding(new Insets(0, 0, 16, 6));

        VBox brandText = new VBox(2);
        Label brandName = new Label("AttendX");
        brandName.getStyleClass().add("brand-title");
        Label brandDesc = new Label("Enterprise Desktop");
        brandDesc.setStyle("-fx-font-size: 11px; -fx-text-fill: #6B7280;");
        brandText.getChildren().addAll(brandName, brandDesc);

        Label badge = new Label("DESKTOP");
        badge.getStyleClass().add("brand-badge");

        brandBox.getChildren().addAll(brandText, badge);
        sidebar.getChildren().add(brandBox);

        // Nav items
        addNavItem(sidebar, "DASHBOARD", "📊 لوحة التحكم", () -> showView(getDashboardView().getView()));
        addNavItem(sidebar, "SESSION", "⚡ كشك QR المباشر", () -> showView(getLiveSessionView().getView()));
        addNavItem(sidebar, "EMPLOYEES", "👥 الموظفين", () -> showView(getEmployeesView().getView()));
        addNavItem(sidebar, "ATTENDANCE", "⏱ الحضور والغياب", () -> showView(getAttendanceView().getView()));
        addNavItem(sidebar, "LEAVES", "🌴 طلبات الإجازات", () -> showView(getLeavesView().getView()));
        addNavItem(sidebar, "WARNINGS", "⚠️ التحذيرات", () -> showView(getWarningsView().getView()));
        addNavItem(sidebar, "REPORTS", "📈 التقارير والتصدير", () -> showView(getReportsView().getView()));
        addNavItem(sidebar, "SETTINGS", "⚙ إعدادات النظام", () -> showView(getSettingsView().getView()));
        addNavItem(sidebar, "AUDIT", "📜 سجل التدقيق", () -> showView(getAuditLogsView().getView()));

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        sidebar.getChildren().add(spacer);

        // User profile card at bottom of sidebar
        VBox userCard = new VBox(4);
        userCard.setStyle("-fx-background-color: #161F30; -fx-padding: 12px; -fx-background-radius: 8px; -fx-border-color: #1F2937; -fx-border-radius: 8px;");

        Label userName = new Label(AuthManager.getInstance().getFullName());
        userName.setStyle("-fx-font-weight: bold; -fx-text-fill: #FFFFFF; -fx-font-size: 13px;");

        Label userPerms = new Label(AuthManager.getInstance().getPermissions().size() + " صلاحية نشطة");
        userPerms.setStyle("-fx-text-fill: #9CA3AF; -fx-font-size: 11px;");

        Button logoutBtn = new Button("تسجيل الخروج");
        logoutBtn.getStyleClass().add("btn-secondary");
        logoutBtn.setMaxWidth(Double.MAX_VALUE);
        logoutBtn.setStyle("-fx-padding: 4px; -fx-font-size: 11px;");
        logoutBtn.setOnAction(e -> {
            if (autoRefreshTimeline != null) autoRefreshTimeline.stop();
            AuthManager.getInstance().clear();
            DesktopApplication.showLoginView();
        });

        userCard.getChildren().addAll(userName, userPerms, logoutBtn);
        sidebar.getChildren().add(userCard);

        root.setLeft(sidebar);

        // --- CONTENT AREA ---
        contentArea = new StackPane();
        contentArea.setStyle("-fx-background-color: #0B0F19;");
        root.setCenter(contentArea);

        // Start on Dashboard
        navigateTo("DASHBOARD");

        // Auto-refresh active view every 5 seconds
        autoRefreshTimeline = new Timeline(new KeyFrame(Duration.seconds(5), e -> refreshView(currentViewKey)));
        autoRefreshTimeline.setCycleCount(Timeline.INDEFINITE);
        autoRefreshTimeline.play();
    }

    private void addNavItem(VBox sidebar, String key, String label, Runnable action) {
        Button btn = new Button(label);
        btn.getStyleClass().add("nav-button");
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setOnAction(e -> {
            currentViewKey = key;
            setActiveButton(key);
            action.run();
            refreshView(key);
        });
        navButtons.put(key, btn);
        sidebar.getChildren().add(btn);
    }

    private void setActiveButton(String activeKey) {
        navButtons.forEach((k, btn) -> {
            if (k.equals(activeKey)) {
                if (!btn.getStyleClass().contains("active")) {
                    btn.getStyleClass().add("active");
                }
            } else {
                btn.getStyleClass().remove("active");
            }
        });
    }

    public void navigateTo(String key) {
        Button btn = navButtons.get(key);
        if (btn != null) {
            btn.fire();
        }
    }

    private void showView(Parent view) {
        contentArea.getChildren().setAll(view);
    }

    private DashboardView getDashboardView() {
        if (dashboardView == null) dashboardView = new DashboardView(this);
        return dashboardView;
    }

    private LiveSessionView getLiveSessionView() {
        if (liveSessionView == null) liveSessionView = new LiveSessionView();
        return liveSessionView;
    }

    private EmployeesView getEmployeesView() {
        if (employeesView == null) employeesView = new EmployeesView();
        return employeesView;
    }

    private AttendanceView getAttendanceView() {
        if (attendanceView == null) attendanceView = new AttendanceView();
        return attendanceView;
    }

    private LeavesView getLeavesView() {
        if (leavesView == null) leavesView = new LeavesView();
        return leavesView;
    }

    private WarningsView getWarningsView() {
        if (warningsView == null) warningsView = new WarningsView();
        return warningsView;
    }

    private ReportsView getReportsView() {
        if (reportsView == null) reportsView = new ReportsView();
        return reportsView;
    }

    private SettingsView getSettingsView() {
        if (settingsView == null) settingsView = new SettingsView();
        return settingsView;
    }

    private AuditLogsView getAuditLogsView() {
        if (auditLogsView == null) auditLogsView = new AuditLogsView();
        return auditLogsView;
    }

    private void refreshView(String key) {
        if (key == null) return;
        switch (key) {
            case "DASHBOARD" -> { if (dashboardView != null) dashboardView.loadData(); }
            case "EMPLOYEES" -> { if (employeesView != null) employeesView.loadEmployees(); }
            case "ATTENDANCE" -> { if (attendanceView != null) attendanceView.loadRecords(); }
            case "LEAVES" -> { if (leavesView != null) leavesView.loadLeaves(); }
            case "WARNINGS" -> { if (warningsView != null) warningsView.loadWarnings(); }
            case "AUDIT" -> { if (auditLogsView != null) auditLogsView.loadLogs(); }
            default -> {}
        }
    }

    public Parent getView() {
        return root;
    }
}
