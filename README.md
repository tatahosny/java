# Enterprise Employee Attendance Management System

A production-grade, enterprise-scale Employee Attendance Management System consisting of two applications sharing one centralized backend and one PostgreSQL database hosted on Neon.

---

## 🏛 System Architecture

The solution is divided into two primary projects:

```
├── employee-attendance-java/
│   ├── backend/               # Spring Boot 3.x REST API
│   │   ├── src/main/java/     # Core Business Logic, Security & Attendance Engine
│   │   ├── src/main/resources/# Liquibase/Flyway migrations (V1 & V2) & configs
│   │   └── pom.xml
│   ├── desktop/               # JavaFX Modern Desktop Application
│   │   ├── src/main/java/     # Admin Control Center, Live QR Kiosk, Tables
│   │   ├── src/main/resources/# Dark sleek CSS design system
│   │   └── pom.xml
│   └── pom.xml                # Multi-module Maven Parent
│
└── employee-attendance-web/   # Next.js 14 Employee Web & Mobile Portal
    ├── src/app/scanner/       # Real-time QR scanner with animated laser reticle
    ├── src/app/login/         # Employee credentials login
    ├── src/app/my-attendance/ # Personal attendance history & delay records
    ├── src/app/my-leaves/     # Absence allowance & time-off applications
    └── package.json
```

---

## 🔑 Key Features & Security Design

1. **JavaFX Desktop Control Center (Administrative Core)**:
   - Complete operations cockpit: Attendance Sessions, QR Kiosks, Employee Directory, Disciplinary Warnings, Leave Management, System Settings, and Audit Trail.
   - **Unified Permission System**: No fixed hardcoded roles. Every administrative action is guarded by dynamic, fine-grained permissions.

2. **Dynamic 15-Second Rotating QR Codes**:
   - High-security attendance validation using cryptographic JWT nonces signed server-side.
   - Automatic 15-second rotation prevents photo copying, screenshot forwarding, or buddy punching.
   - Replay protection with single-use nonce consumption.

3. **Core Attendance Engine**:
   - Accurate automatic classification of `PRESENT`, `LATE`, `EARLY_DEPARTURE`, `LATE_AND_EARLY`, `ABSENT`, and `APPROVED_LEAVE`.
   - Real-time delay calculations based on working schedule shifts and grace periods.
   - Detection of missing checkouts at end of business day.

4. **Next.js Employee Portal (Mobile & Web)**:
   - Mobile-first interface for employees.
   - Instant camera scanner using HTML5 video stream.
   - Minimalist, secure, employee-facing access only — administrative capabilities are strictly isolated in JavaFX.

5. **Shared Neon PostgreSQL Database**:
   - Enterprise schema with full foreign keys, audit logging, and indexes.
   - Seeded with comprehensive permissions and initial administrator credentials.

---

## 🚀 Quick Start Guide

### 1. Spring Boot Backend
```bash
cd employee-attendance-java/backend
mvn spring-boot:run
```
API runs on: `http://localhost:8080`

### 2. JavaFX Desktop Application
```bash
cd employee-attendance-java/desktop
mvn javafx:run
```

**Default Admin Credentials**:
- **Username**: `admin`
- **Password**: `Admin@123456`

### 3. Next.js Employee Web Portal
```bash
cd employee-attendance-web
npm install
npm run dev
```
Web Portal runs on: `http://localhost:3000`
