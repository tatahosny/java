package com.company.attendance.desktop.views;

import com.company.attendance.desktop.api.ApiClient;
import com.company.attendance.desktop.model.AttendanceRecordDto;
import com.company.attendance.desktop.model.SessionDto;
import com.company.attendance.desktop.util.AlertHelper;
import com.company.attendance.desktop.util.QrGenerator;
import com.fasterxml.jackson.core.type.TypeReference;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.util.Duration;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class LiveSessionView {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            .withZone(ZoneId.systemDefault());

    private final VBox root;
    private final ComboBox<SessionDto> sessionPicker = new ComboBox<>();
    private final ImageView qrImageView = new ImageView();
    private final Label qrPlaceholder = new Label("Click '+ Start New Session'\nto display live QR code");
    private final Label countdownLabel = new Label("15s");
    private final ProgressBar rotationProgress = new ProgressBar(1.0);
    private final Label sessionStatusBadge = new Label("NO ACTIVE SESSION");
    private final Label attendeesCountVal = new Label("0");
    private final TableView<AttendanceRecordDto> liveAttendeesTable = new TableView<>();

    private SessionDto currentSession;
    private Timeline rotationTimer;
    private int secondsRemaining = 15;
    private static final int ROTATION_INTERVAL_SECONDS = 15;
    private String qrMode = "CHECK_IN";
    private final ToggleButton checkInModeBtn = new ToggleButton("🟢 QR تسجيل الدخول");
    private final ToggleButton checkOutModeBtn = new ToggleButton("🟠 QR تسجيل الخروج");

    public LiveSessionView() {
        root = new VBox(20);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #0B0F19;");

        // Top Control Bar
        HBox topBar = new HBox(16);
        topBar.setAlignment(Pos.CENTER_LEFT);

        VBox titleBox = new VBox(4);
        Label title = new Label("كشك الحضور والانصراف المباشر (QR)");
        title.getStyleClass().add("page-title");
        Label subtitle = new Label("جلسات QR دوارة كل 15 ثانية لتسجيل حضور أو انصراف الموظفين بأمان");
        subtitle.getStyleClass().add("page-subtitle");
        titleBox.getChildren().addAll(title, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button newSessionBtn = new Button("+ بدء جلسة جديدة");
        newSessionBtn.getStyleClass().add("btn-primary");
        newSessionBtn.setOnAction(e -> showStartSessionDialog());

        topBar.getChildren().addAll(titleBox, spacer, new Label("الجلسة:"), sessionPicker, newSessionBtn);

        sessionPicker.setPrefWidth(260);
        sessionPicker.setOnAction(e -> {
            SessionDto selected = sessionPicker.getSelectionModel().getSelectedItem();
            if (selected != null) {
                selectSession(selected);
            }
        });

        // Main Content Split: Left (QR Kiosk Display) & Right (Live Scan Logs)
        HBox mainSplit = new HBox(20);
        VBox.setVgrow(mainSplit, Priority.ALWAYS);

        // --- LEFT CARD: QR CODE DISPLAY ---
        VBox qrCard = new VBox(16);
        qrCard.setAlignment(Pos.CENTER);
        qrCard.getStyleClass().add("card");
        qrCard.setPrefWidth(460);
        qrCard.setStyle("-fx-background-color: #111827; -fx-border-color: #1F2937; -fx-padding: 24px;");

        HBox statusBox = new HBox(12);
        statusBox.setAlignment(Pos.CENTER);
        sessionStatusBadge.getStyleClass().add("brand-badge");
        statusBox.getChildren().addAll(new Label("الحالة:"), sessionStatusBadge);

        // Mode Switcher: CHECK_IN vs CHECK_OUT QR
        ToggleGroup modeGroup = new ToggleGroup();
        checkInModeBtn.setToggleGroup(modeGroup);
        checkOutModeBtn.setToggleGroup(modeGroup);
        checkInModeBtn.setSelected(true);
        checkInModeBtn.getStyleClass().add("btn-primary");
        checkOutModeBtn.getStyleClass().add("btn-secondary");

        checkInModeBtn.setOnAction(e -> {
            qrMode = "CHECK_IN";
            checkInModeBtn.getStyleClass().setAll("button", "btn-primary");
            checkOutModeBtn.getStyleClass().setAll("button", "btn-secondary");
            if (currentSession != null && "ACTIVE".equals(currentSession.getStatus())) {
                fetchNextQrToken();
            }
        });
        checkOutModeBtn.setOnAction(e -> {
            qrMode = "CHECK_OUT";
            checkOutModeBtn.getStyleClass().setAll("button", "btn-primary");
            checkInModeBtn.getStyleClass().setAll("button", "btn-secondary");
            if (currentSession != null && "ACTIVE".equals(currentSession.getStatus())) {
                fetchNextQrToken();
            }
        });

        HBox modeBar = new HBox(8, checkInModeBtn, checkOutModeBtn);
        modeBar.setAlignment(Pos.CENTER);

        // QR Image Container with rounded glow border
        StackPane qrBox = new StackPane();
        qrBox.setStyle("-fx-background-color: #FFFFFF; -fx-padding: 16px; -fx-background-radius: 16px; -fx-effect: dropshadow(gaussian, rgba(99,102,241,0.25), 20, 0, 0, 4);");
        qrBox.setMaxSize(320, 320);

        qrImageView.setFitWidth(280);
        qrImageView.setFitHeight(280);
        qrImageView.setPreserveRatio(true);
        qrPlaceholder.setStyle("-fx-text-fill: #475569; -fx-font-size: 13px; -fx-font-weight: bold; -fx-text-alignment: CENTER;");
        qrPlaceholder.setWrapText(true);
        qrBox.getChildren().addAll(qrPlaceholder, qrImageView);

        // Countdown Timer
        VBox timerBox = new VBox(6);
        timerBox.setAlignment(Pos.CENTER);
        Label timerHeader = new Label("يتجدد الرمز خلال:");
        timerHeader.setStyle("-fx-text-fill: #9CA3AF; -fx-font-size: 12px;");
        countdownLabel.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #22D3EE;");

        rotationProgress.setPrefWidth(300);
        rotationProgress.setStyle("-fx-accent: #06B6D4;");

        timerBox.getChildren().addAll(timerHeader, countdownLabel, rotationProgress);

        // Session Actions (Pause, Resume, Close)
        HBox actionsBox = new HBox(12);
        actionsBox.setAlignment(Pos.CENTER);

        Button pauseBtn = new Button("⏸ إيقاف / استئناف");
        pauseBtn.getStyleClass().add("btn-secondary");
        pauseBtn.setOnAction(e -> togglePauseSession());

        Button closeBtn = new Button("⏹ إغلاق الجلسة");
        closeBtn.getStyleClass().add("btn-danger");
        closeBtn.setOnAction(e -> closeSession());

        actionsBox.getChildren().addAll(pauseBtn, closeBtn);

        qrCard.getChildren().addAll(statusBox, modeBar, qrBox, timerBox, actionsBox);

        // --- RIGHT CARD: LIVE ATTENDEE SCAN LOG ---
        VBox rightCard = new VBox(16);
        rightCard.getStyleClass().add("card");
        HBox.setHgrow(rightCard, Priority.ALWAYS);

        HBox rightHeader = new HBox(16);
        rightHeader.setAlignment(Pos.CENTER_LEFT);

        VBox rightTitleBox = new VBox(2);
        Label logTitle = new Label("سجل المسح المباشر");
        logTitle.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #FFFFFF;");
        Label logSub = new Label("عمليات التحقق الفوري من حضور وانصراف الموظفين");
        logSub.setStyle("-fx-font-size: 12px; -fx-text-fill: #9CA3AF;");
        rightTitleBox.getChildren().addAll(logTitle, logSub);

        Region rightSpacer = new Region();
        HBox.setHgrow(rightSpacer, Priority.ALWAYS);

        VBox countBox = new VBox(2);
        countBox.setAlignment(Pos.CENTER_RIGHT);
        Label countLabel = new Label("الحضور المسجل");
        countLabel.setStyle("-fx-font-size: 10px; -fx-font-weight: bold; -fx-text-fill: #10B981;");
        attendeesCountVal.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #10B981;");
        countBox.getChildren().addAll(countLabel, attendeesCountVal);

        rightHeader.getChildren().addAll(rightTitleBox, rightSpacer, countBox);

        setupLiveTable();
        VBox.setVgrow(liveAttendeesTable, Priority.ALWAYS);

        rightCard.getChildren().addAll(rightHeader, liveAttendeesTable);

        mainSplit.getChildren().addAll(qrCard, rightCard);
        root.getChildren().addAll(topBar, mainSplit);

        loadActiveSessions();
    }

    private void setupLiveTable() {
        TableColumn<AttendanceRecordDto, String> codeCol = new TableColumn<>("EMP CODE");
        codeCol.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().getEmployee() != null ? data.getValue().getEmployee().getEmployeeCode() : ""));
        codeCol.setPrefWidth(110);

        TableColumn<AttendanceRecordDto, String> nameCol = new TableColumn<>("FULL NAME");
        nameCol.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().getEmployee() != null ? data.getValue().getEmployee().getFullName() : ""));
        nameCol.setPrefWidth(180);

        TableColumn<AttendanceRecordDto, String> deptCol = new TableColumn<>("DEPARTMENT");
        deptCol.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().getEmployee() != null && data.getValue().getEmployee().getDepartment() != null
                        ? data.getValue().getEmployee().getDepartment().getName() : "-"));
        deptCol.setPrefWidth(140);

        TableColumn<AttendanceRecordDto, String> timeCol = new TableColumn<>("وقت الدخول (التاريخ والساعة)");
        timeCol.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().getCheckInTime() != null ? DT_FMT.format(data.getValue().getCheckInTime()) : "-"));
        timeCol.setPrefWidth(175);

        TableColumn<AttendanceRecordDto, String> statusCol = new TableColumn<>("STATUS");
        statusCol.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getStatus()));
        statusCol.setPrefWidth(120);

        liveAttendeesTable.getColumns().addAll(List.of(codeCol, nameCol, deptCol, timeCol, statusCol));
    }

    public void loadActiveSessions() {
        ApiClient.getInstance().getAsync("/sessions?date=" + LocalDate.now(), new TypeReference<Map<String, Object>>() {})
                .thenAccept(res -> {
                    if (res != null && res.containsKey("data")) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> data = (Map<String, Object>) res.get("data");
                        @SuppressWarnings("unchecked")
                        List<Map<String, Object>> content = (List<Map<String, Object>>) data.get("content");
                        if (content != null) {
                            List<SessionDto> sessions = ApiClient.getInstance().getObjectMapper().convertValue(
                                    content, new TypeReference<List<SessionDto>>() {});
                            Platform.runLater(() -> {
                                sessionPicker.getItems().setAll(sessions);
                                if (!sessions.isEmpty()) {
                                    SessionDto preferred = sessions.stream()
                                            .filter(s -> "ACTIVE".equals(s.getStatus()))
                                            .findFirst()
                                            .orElse(sessions.get(0));
                                    sessionPicker.getSelectionModel().select(preferred);
                                    selectSession(preferred);
                                }
                            });
                        }
                    }
                }).exceptionally(ex -> null);
    }

    private void selectSession(SessionDto session) {
        this.currentSession = session;
        sessionStatusBadge.setText(session.getStatus());

        if (rotationTimer != null) {
            rotationTimer.stop();
        }

        if ("ACTIVE".equals(session.getStatus())) {
            qrPlaceholder.setVisible(false);
            startRotationCycle();
        } else {
            qrImageView.setImage(null);
            qrPlaceholder.setVisible(true);
            countdownLabel.setText("SESSION " + session.getStatus());
        }
        loadSessionAttendees();
    }

    private void startRotationCycle() {
        fetchNextQrToken();
        secondsRemaining = ROTATION_INTERVAL_SECONDS;

        rotationTimer = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            secondsRemaining--;
            countdownLabel.setText(secondsRemaining + "s");
            rotationProgress.setProgress((double) secondsRemaining / ROTATION_INTERVAL_SECONDS);

            if (secondsRemaining <= 0) {
                secondsRemaining = ROTATION_INTERVAL_SECONDS;
                fetchNextQrToken();
                loadSessionAttendees();
            }
        }));
        rotationTimer.setCycleCount(Timeline.INDEFINITE);
        rotationTimer.play();
    }

    private void fetchNextQrToken() {
        if (currentSession == null) return;

        ApiClient.getInstance().getAsync("/sessions/" + currentSession.getId() + "/qr?mode=" + qrMode, new TypeReference<Map<String, Object>>() {})
                .thenAccept(res -> {
                    if (res != null && res.containsKey("data")) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> data = (Map<String, Object>) res.get("data");
                        String tokenPayload = data.get("token") != null
                                ? String.valueOf(data.get("token"))
                                : (data.get("tokenPayload") != null ? String.valueOf(data.get("tokenPayload")) : null);

                        if (tokenPayload != null) {
                            Image qrImg = QrGenerator.generateQrImage(tokenPayload, 280, 280);
                            Platform.runLater(() -> {
                                qrPlaceholder.setVisible(false);
                                qrImageView.setImage(qrImg);
                            });
                        }
                    }
                }).exceptionally(ex -> {
                    Platform.runLater(() -> AlertHelper.showError("QR Fetch Error", ex.getMessage()));
                    return null;
                });
    }

    private void loadSessionAttendees() {
        if (currentSession == null) return;

        ApiClient.getInstance().getAsync("/attendance?sessionId=" + currentSession.getId(), new TypeReference<Map<String, Object>>() {})
                .thenAccept(res -> {
                    if (res != null && res.containsKey("data")) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> data = (Map<String, Object>) res.get("data");
                        @SuppressWarnings("unchecked")
                        List<Map<String, Object>> content = (List<Map<String, Object>>) data.get("content");
                        if (content != null) {
                            List<AttendanceRecordDto> list = ApiClient.getInstance().getObjectMapper().convertValue(
                                    content, new TypeReference<List<AttendanceRecordDto>>() {});
                            Platform.runLater(() -> {
                                liveAttendeesTable.getItems().setAll(list);
                                attendeesCountVal.setText(String.valueOf(list.size()));
                            });
                        }
                    }
                }).exceptionally(ex -> null);
    }

    private void showStartSessionDialog() {
        Dialog<Map<String, Object>> dialog = new Dialog<>();
        dialog.setTitle("بدء جلسة حضور جديدة");
        dialog.setHeaderText("حدد اسم الجلسة وقواعد التأخير والغياب من لحظة فتح الجلسة.");

        ButtonType createButtonType = new ButtonType("تشغيل الجلسة", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(createButtonType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 80, 10, 10));

        TextField nameField = new TextField("وردية الصباح - " + LocalDate.now());
        DatePicker datePicker = new DatePicker(LocalDate.now());
        TextField graceField = new TextField("15");
        TextField cutoffField = new TextField("60");
        TextField workDurField = new TextField("480");

        grid.add(new Label("اسم الجلسة:"), 0, 0); grid.add(nameField, 1, 0);
        grid.add(new Label("التاريخ:"), 0, 1); grid.add(datePicker, 1, 1);
        grid.add(new Label("السماح قبل التأخير (دقيقة):"), 0, 2); grid.add(graceField, 1, 2);
        grid.add(new Label("عدم احتساب حضور بعد (دقيقة):"), 0, 3); grid.add(cutoffField, 1, 3);
        grid.add(new Label("مدة العمل للانصراف (دقيقة):"), 0, 4); grid.add(workDurField, 1, 4);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == createButtonType) {
                int grace = 15;
                int cutoff = 60;
                int duration = 480;
                try {
                    grace = Math.max(0, Integer.parseInt(graceField.getText().trim()));
                    cutoff = Math.max(0, Integer.parseInt(cutoffField.getText().trim()));
                    duration = Math.max(1, Integer.parseInt(workDurField.getText().trim()));
                } catch (NumberFormatException ignored) {}
                return Map.of(
                        "name", nameField.getText().trim(),
                        "sessionDate", datePicker.getValue().toString(),
                        "graceMinutes", grace,
                        "absentCutoffMinutes", cutoff,
                        "workDurationMinutes", duration
                );
            }
            return null;
        });

        dialog.showAndWait().ifPresent(body -> {
            ApiClient.getInstance().postAsync("/sessions", body, new TypeReference<Map<String, Object>>() {})
                    .thenCompose(res -> {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> created = res != null ? (Map<String, Object>) res.get("data") : null;
                        Object idObj = created != null ? created.get("id") : null;
                        if (idObj != null) {
                            return ApiClient.getInstance().postAsync("/sessions/" + idObj + "/start", Map.of(), new TypeReference<Map<String, Object>>() {});
                        }
                        return java.util.concurrent.CompletableFuture.completedFuture(res);
                    })
                    .thenAccept(res -> {
                        Platform.runLater(() -> {
                            AlertHelper.showInfo("تم تشغيل الجلسة", "الجلسة نشطة الآن وتدور رموز QR تلقائياً.");
                            loadActiveSessions();
                        });
                    }).exceptionally(ex -> {
                        Platform.runLater(() -> AlertHelper.showError("خطأ", ex.getMessage()));
                        return null;
                    });
        });
    }

    private void togglePauseSession() {
        if (currentSession == null) return;
        boolean canStart = "PAUSED".equals(currentSession.getStatus()) || "CREATED".equals(currentSession.getStatus());
        String action = canStart ? "start" : "pause";

        ApiClient.getInstance().postAsync("/sessions/" + currentSession.getId() + "/" + action, null, new TypeReference<Map<String, Object>>() {})
                .thenAccept(res -> {
                    Platform.runLater(() -> {
                        loadActiveSessions();
                    });
                }).exceptionally(ex -> {
                    Platform.runLater(() -> AlertHelper.showError("Error", ex.getMessage()));
                    return null;
                });
    }

    private void closeSession() {
        if (currentSession == null) return;
        if (!AlertHelper.showConfirm("Close Session", "Are you sure you want to CLOSE this session? No more scans will be accepted.")) {
            return;
        }

        ApiClient.getInstance().postAsync("/sessions/" + currentSession.getId() + "/close", null, new TypeReference<Map<String, Object>>() {})
                .thenAccept(res -> {
                    Platform.runLater(() -> {
                        if (rotationTimer != null) rotationTimer.stop();
                        loadActiveSessions();
                    });
                }).exceptionally(ex -> {
                    Platform.runLater(() -> AlertHelper.showError("Error", ex.getMessage()));
                    return null;
                });
    }

    public Parent getView() {
        return root;
    }
}
