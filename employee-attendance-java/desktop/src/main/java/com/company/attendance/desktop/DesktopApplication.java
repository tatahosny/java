package com.company.attendance.desktop;

import com.company.attendance.desktop.views.LoginView;
import com.company.attendance.desktop.views.MainShellView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class DesktopApplication extends Application {

    private static Stage primaryStage;

    @Override
    public void start(Stage stage) {
        primaryStage = stage;
        primaryStage.setTitle("Employee Attendance Management System - Control Center");
        primaryStage.setMinWidth(1100);
        primaryStage.setMinHeight(700);

        showLoginView();
        primaryStage.show();
    }

    public static void showLoginView() {
        LoginView loginView = new LoginView();
        Scene scene = new Scene(loginView.getView(), 1100, 700);
        scene.getStylesheets().add(DesktopApplication.class.getResource("/styles/app.css").toExternalForm());
        primaryStage.setScene(scene);
        primaryStage.centerOnScreen();
    }

    public static void showMainShellView() {
        MainShellView mainShellView = new MainShellView();
        Scene scene = new Scene(mainShellView.getView(), 1280, 800);
        scene.getStylesheets().add(DesktopApplication.class.getResource("/styles/app.css").toExternalForm());
        primaryStage.setScene(scene);
        primaryStage.centerOnScreen();
    }

    public static Stage getPrimaryStage() {
        return primaryStage;
    }

    public static void main(String[] args) {
        Application.launch(DesktopApplication.class, args);
    }
}
