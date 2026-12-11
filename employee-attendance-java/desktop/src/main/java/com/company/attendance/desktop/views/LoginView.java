package com.company.attendance.desktop.views;

import com.company.attendance.desktop.DesktopApplication;
import com.company.attendance.desktop.api.ApiClient;
import com.company.attendance.desktop.api.AuthManager;
import com.fasterxml.jackson.core.type.TypeReference;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class LoginView {

    private final VBox root;

    public LoginView() {
        root = new VBox();
        root.setAlignment(Pos.CENTER);
        root.setStyle("-fx-background-color: #0B0F19;");

        VBox card = new VBox(20);
        card.setMaxWidth(420);
        card.setAlignment(Pos.CENTER);
        card.getStyleClass().add("card");
        card.setStyle("-fx-padding: 36px; -fx-border-color: #1F2937; -fx-border-radius: 16px; -fx-background-radius: 16px; -fx-background-color: #111827;");

        // Header
        Label badge = new Label("مركز التحكم الإداري");
        badge.getStyleClass().add("brand-badge");

        Label title = new Label("تسجيل الدخول");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #FFFFFF;");

        Label subtitle = new Label("سجّل دخولك بحساب الإدارة للمتابعة");
        subtitle.setStyle("-fx-font-size: 13px; -fx-text-fill: #9CA3AF;");

        // Server URL input
        Label serverLabel = new Label("رابط الخادم (Server URL)");
        serverLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: #D1D5DB;");
        TextField serverField = new TextField(ApiClient.getInstance().getBaseUrl());
        serverField.setPromptText("http://localhost:8080/api");

        // Username
        Label usernameLabel = new Label("اسم المستخدم");
        usernameLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: #D1D5DB;");
        TextField usernameField = new TextField();
        usernameField.setPromptText("admin");
        usernameField.setText("admin");

        // Password
        Label passwordLabel = new Label("كلمة المرور");
        passwordLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: #D1D5DB;");
        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Enter password");
        passwordField.setText("Admin@123456");

        // Error message label
        Label errorLabel = new Label();
        errorLabel.setStyle("-fx-text-fill: #EF4444; -fx-font-size: 12px;");
        errorLabel.setWrapText(true);
        errorLabel.setVisible(false);

        // Sign In Button
        Button loginButton = new Button("دخول إلى مركز التحكم");
        loginButton.getStyleClass().add("btn-primary");
        loginButton.setMaxWidth(Double.MAX_VALUE);
        loginButton.setStyle("-fx-padding: 12px; -fx-font-size: 14px;");

        ProgressIndicator spinner = new ProgressIndicator();
        spinner.setMaxSize(24, 24);
        spinner.setVisible(false);

        loginButton.setOnAction(e -> {
            String server = serverField.getText().trim();
            String username = usernameField.getText().trim();
            String password = passwordField.getText();

            if (username.isEmpty() || password.isEmpty()) {
                errorLabel.setText("Please enter both username and password.");
                errorLabel.setVisible(true);
                return;
            }

            if (!server.isEmpty()) {
                ApiClient.getInstance().setBaseUrl(server);
            }

            errorLabel.setVisible(false);
            loginButton.setDisable(true);
            spinner.setVisible(true);

            Map<String, String> payload = Map.of(
                    "username", username,
                    "password", password
            );

            ApiClient.getInstance().postAsync("/auth/login", payload, new TypeReference<Map<String, Object>>() {})
                    .thenAccept(response -> {
                        Platform.runLater(() -> {
                            loginButton.setDisable(false);
                            spinner.setVisible(false);

                            if (response != null && response.containsKey("data")) {
                                @SuppressWarnings("unchecked")
                                Map<String, Object> data = (Map<String, Object>) response.get("data");
                                String token = (String) data.get("accessToken");
                                String refresh = (String) data.get("refreshToken");
                                String userIdStr = (String) data.get("userId");
                                String userFullName = (String) data.get("fullName");
                                @SuppressWarnings("unchecked")
                                java.util.List<String> perms = (java.util.List<String>) data.get("permissions");

                                AuthManager.getInstance().setSession(
                                        token,
                                        refresh,
                                        userIdStr != null ? UUID.fromString(userIdStr) : null,
                                        username,
                                        userFullName,
                                        perms != null ? Set.copyOf(perms) : Set.of()
                                );

                                DesktopApplication.showMainShellView();
                            } else {
                                errorLabel.setText("Invalid response from server.");
                                errorLabel.setVisible(true);
                            }
                        });
                    })
                    .exceptionally(ex -> {
                        Platform.runLater(() -> {
                            loginButton.setDisable(false);
                            spinner.setVisible(false);
                            errorLabel.setText(ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage());
                            errorLabel.setVisible(true);
                        });
                        return null;
                    });
        });

        // Trigger on Enter key
        passwordField.setOnAction(e -> loginButton.fire());

        VBox fieldsBox = new VBox(12);
        fieldsBox.getChildren().addAll(
                new VBox(4, serverLabel, serverField),
                new VBox(4, usernameLabel, usernameField),
                new VBox(4, passwordLabel, passwordField),
                errorLabel,
                loginButton,
                spinner
        );

        card.getChildren().addAll(badge, title, subtitle, fieldsBox);
        root.getChildren().add(card);
    }

    public Parent getView() {
        return root;
    }
}
