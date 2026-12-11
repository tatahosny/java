# Employee Attendance Management System - Java

This repository contains the Java components:
1. **`backend/`**: Centralized Spring Boot 3 REST API and Attendance Calculation Engine.
2. **`desktop/`**: JavaFX 21 Desktop Application for complete administrative system control.

## Backend Configuration

Database credentials can be customized in `backend/src/main/resources/application.yml` or via environment variables:
- `DB_URL`: Neon PostgreSQL connection string
- `DB_USERNAME`: Database user
- `DB_PASSWORD`: Database password
- `JWT_SECRET`: Signing secret for authentication and rotating QR tokens

## Running the JavaFX Desktop App

Run the desktop control center:
```bash
cd desktop
mvn javafx:run
```

Or build a standalone shaded JAR:
```bash
mvn clean package
java -jar target/attendance-desktop-1.0.0.jar
```
