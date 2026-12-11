# نظام إدارة حضور وانصراف الموظفين (AttendX Enterprise)

نظام متكامل لإدارة حضور وانصراف الموظفين يتكوّن من **3 تطبيقات متصلة بقاعدة بيانات Neon PostgreSQL مركزية**:
1. **خادم Spring Boot (Java 21)** — الـ REST API المركزي، محرك حساب الحضور، وتوليد رموز QR الدوارة.
2. **تطبيق سطح المكتب للإدارة (JavaFX 21)** — لوحة التحكم الإدارية، كشك الـ QR المباشر (دخول/خروج)، الموظفين، الإجازات، التحذيرات، التقارير، وسجل التدقيق.
3. **بوابة الموظفين على الويب والموبايل (Next.js 14 + Node.js API)** — تعمل محلياً أو على **Vercel** مباشرة، وتحتوي على مسح الـ QR بالكاميرا مع نافذة تأكيد البيانات (موافق/رفض)، سجل الحضور، وطلبات الإجازات.

---

## 🏛 المعمارية العامة (System Architecture)

```
┌───────────────────────────┐         ┌──────────────────────────────────────┐
│  JavaFX Desktop (Admin)   │         │  Next.js Web Portal + Node.js API    │
│  - لوحة التحكم الإدارية   │         │  (Vercel / localhost:3000)           │
│  - كشك QR (دخول / خروج)   │         │  - مسح QR بالكاميرا + نافذة تأكيد   │
└─────────────┬─────────────┘         │  - سجل الحضور + طلبات الإجازات     │
              │ REST (JWT)            └──────────────────┬───────────────────┘
              ▼                                          │
┌───────────────────────────┐                            │
│ Spring Boot Backend (8080)│                            │ SQL (pg + jose)
└─────────────┬─────────────┘                            │
              │                                          │
              └──────────────────┬───────────────────────┘
                                 ▼
                  ┌─────────────────────────────┐
                  │   Neon PostgreSQL Database  │
                  │  (Shared Source of Truth)   │
                  └─────────────────────────────┘
```

---

## 🗺 خارطة الطريق (Project Roadmap)

- **المرحلة 1 — البنية التحتية وقاعدة البيانات**:
  - إنشاء جداول PostgreSQL عبر Flyway (`V1__initial_schema.sql`) وبيانات الصلاحيات والإعدادات الافتراضية (`V2__seed_permissions_and_defaults.sql`).
  - تهيئة حساب المدير الافتراضي تلقائياً عبر `DefaultAdminSeeder`.
- **المرحلة 2 — الخادم المركزي (Spring Boot)**:
  - مصادقة JWT + Refresh Tokens + صلاحيات ديناميكية دقيقة (`user_permissions`).
  - محرك حساب الحضور (`AttendanceCalculationEngine`) لحالات `PRESENT`, `LATE`, `EARLY_DEPARTURE`, `LATE_AND_EARLY`, `ABSENT`, `APPROVED_LEAVE`.
  - نظام QR دوار كل 15 ثانية بوضعين: **تسجيل دخول (`CHECK_IN`)** و**تسجيل خروج (`CHECK_OUT`)** مع منع إعادة الاستخدام (`qr_used_nonces`).
- **المرحلة 3 — تطبيق سطح المكتب (JavaFX)**:
  - تصميم **Midnight Cyan-Emerald** حديث.
  - تجديد تلقائي للتوكن عند `401` عبر `ApiClient`.
  - شاشات كاملة: لوحة التحكم، كشك QR، الموظفين، الحضور والغياب، الإجازات، التحذيرات، التقارير، الإعدادات، وسجل التدقيق.
- **المرحلة 4 — بوابة الويب الكاملة (Next.js + Node.js API على Vercel)**:
  - مسارات API بـ Node.js (`pg`, `bcryptjs`, `jose`) متوافقة 100% مع توقيع QR الجافا وقاعدة بيانات Neon.
  - ماسح كاميرا متوافق مع الهواتف والكمبيوتر مع **إيقاف فوري للمسح وظهور نافذة تأكيد (موافق / رفض)** تعرض كامل بيانات الموظف والعملية قبل الحفظ.

---

## 🚀 طريقة التشغيل

### 1. التشغيل المحلي (Windows)
- تأكد من ضبط متغيرات البيئة للـ Backend (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `QR_SIGNING_SECRET`).
- شغّل الخدمات الثلاث:
  - **الـ Backend**: `run-backend.bat` (يعمل على `http://localhost:8080`)
  - **تطبيق سطح المكتب**: `run-desktop.bat` (بيانات الدخول الافتراضية: `admin` / `Admin@123456`)
  - **موقع الويب**: `run-web.bat` (يعمل على `http://localhost:3000`)

### 2. النشر على Vercel (موقع الويب + Node.js API)
1. اربط مستودع GitHub بمشروع Vercel واجعل **Root Directory** = `employee-attendance-web`.
2. أضف متغيرات البيئة التالية في Vercel (كما في `employee-attendance-web/.env.example`):
   - `DATABASE_URL`: رابط اتصال Neon PostgreSQL.
   - `JWT_SECRET`: مفتاح Base64 (نفس المفتاح المستخدم في الـ Backend المحلي).
   - `QR_SIGNING_SECRET`: مفتاح Base64 (نفس المفتاح المستخدم في الـ Backend المحلي لتتمكن من مسح QR البرنامج اللوكل من الموقع).
   - `NEXT_PUBLIC_API_URL`: `/api`

---

## 📂 هيكل المشروع والشرح التفصيلي لكل ملف

### 1. ملفات الجذر (`Root`)
| الملف | الوظيفة |
|---|---|
| `pom.xml` | ملف Maven الأب في الجذر لربط الوحدات. |
| `README.md` | التوثيق الرئيسي للمشروع وخارطة الطريق وطريقة التشغيل. |
| `.gitignore` | يستبعد مجلدات البناء والأدوات والأسرار (`target/`, `node_modules/`, `.next/`, `tools/`, `.env*`). |
| `run-all.bat` | سكربت تشغيل الـ Backend والـ Desktop والـ Web معاً في نوافذ منفصلة. |
| `run-backend.bat` | يشغّل خادم Spring Boot باستخدام JDK 21 وMaven من مجلد `tools/`. |
| `run-desktop.bat` | يشغّل تطبيق JavaFX Control Center عبر `mvn javafx:run`. |
| `run-web.bat` | يشغّل خادم Next.js عبر `npm run dev` على المنفذ `3000`. |

---

### 2. الخادم المركزي (`employee-attendance-java/backend`)

#### الإعدادات وقاعدة البيانات (`resources`)
| الملف | الوظيفة |
|---|---|
| `backend/pom.xml` | تبعيات Spring Boot 3.2.5، JPA، Security، PostgreSQL، Flyway، JJWT، وActuator. |
| `backend/.env.example` | قالب متغيرات البيئة المطلوبة لتشغيل الـ Backend. |
| `src/main/resources/application.yml` | إعدادات Spring Boot، اتصال HikariCP، Flyway، Jackson، وJWT/QR. |
| `db/migration/V1__initial_schema.sql` | إنشاء جميع جداول قاعدة البيانات (الموظفون، الجلسات، الـ QR، الحضور، الإجازات، التحذيرات، التدقيق). |
| `db/migration/V2__seed_permissions_and_defaults.sql` | بذر الصلاحيات (32 صلاحية)، الأقسام، المسميات الوظيفية، أنواع الإجازات، جدول الدوام الافتراضي، والإعدادات. |

#### نواة التطبيق والإعدادات (`config` & `common`)
| الملف | الوظيفة |
|---|---|
| `AttendanceApiApplication.java` | نقطة انطلاق تطبيق Spring Boot (`@EnableScheduling`, `@EnableAsync`). |
| `config/AppConfig.java` | قراءة إعدادات JWT وQR وCORS من `application.yml`. |
| `config/CorsConfig.java` | تهيئة سياسة CORS للسماح لطلبات الواجهة الأمامية. |
| `config/DefaultAdminSeeder.java` | إنشاء حساب `admin` الافتراضي (`Admin@123456`) ومنحه كافة الصلاحيات تلقائياً عند التشغيل. |
| `config/JpaConfig.java` | تفعيل `@EnableJpaAuditing` لتعبئة `createdAt` و`updatedAt` تلقائياً. |
| `common/ApiResponse.java` | الغلاف الموحد لاستجابات الـ API (`success`, `status`, `message`, `data`). |
| `common/BaseEntity.java` | كلاس أساسي مشترك للحقول الزمنية للكيانات. |
| `common/BusinessException.java` | استثناء مخصص لأخطاء منطق العمل مع كود HTTP مناسب. |
| `common/GlobalExceptionHandler.java` | معالج أخطاء عام لتحويل الاستثناءات إلى استجابة `ApiResponse` منظمة. |
| `common/PagedResponse.java` | غلاف موحد للنتائج المقسمة إلى صفحات (`content`, `totalElements`, `totalPages`). |

#### المصادقة والأمان (`auth` & `security`)
| الملف | الوظيفة |
|---|---|
| `auth/AuthController.java` | نقاط نهاية `/api/auth/login` و`/refresh` و`/revoke` و`/validate`. |
| `auth/AuthService.java` | منطق التحقق من كلمة المرور، قفل الحساب عند تكرار الخطأ، وإصدار/تدوير Refresh Tokens. |
| `auth/LoginRequest.java` | DTO لبيانات طلب تسجيل الدخول. |
| `auth/AuthResponse.java` | DTO لاستجابة الدخول متضمنة التوكن والصلاحيات وبيانات الموظف. |
| `auth/RefreshToken.java` | كيان تخزين رموز التحديث المشفرة في `user_refresh_tokens`. |
| `auth/RefreshTokenRepository.java` | مستودع JPA لإدارة واسترجاع وإبطال رموز التحديث. |
| `security/SecurityConfig.java` | إعدادات Spring Security، BCrypt، الجلسات عديمة الحالة (Stateless)، وفلتر JWT. |
| `security/JwtTokenProvider.java` | توليد والتحقق من رموز JWT للوصول والتحديث. |
| `security/JwtAuthenticationFilter.java` | فلتر يفحص التوكن في كل طلب HTTP ويضع هوية المستخدم في السياق الأمني. |
| `security/JwtAuthEntryPoint.java` | معالج الرد `401 Unauthorized` عند غياب أو تلف التوكن. |
| `security/CustomAccessDeniedHandler.java` | معالج الرد `403 Forbidden` عند نقص الصلاحيات. |
| `security/UserDetailsServiceImpl.java` | تحميل المستخدم وصلاحياته لـ Spring Security. |
| `security/UserPrincipal.java` | تمثيل المستخدم المصادق عليه داخل الطلب. |
| `security/PermissionChecker.java` | أداة التحقق البرمجي من الصلاحيات (`requirePermission`). |

#### الموظفون والصلاحيات (`employees` & `permissions`)
| الملف | الوظيفة |
|---|---|
| `employees/Employee.java` | كيان الموظف وربطه بالمستخدم والقسم والمسمى الوظيفي. |
| `employees/UserEntity.java` | كيان حساب الدخول المرتبط بالموظف. |
| `employees/Department.java` & `DepartmentRepository.java` | كيان ومستودع الأقسام. |
| `employees/JobTitle.java` & `JobTitleRepository.java` | كيان ومستودع المسميات الوظيفية. |
| `employees/EmployeeRepository.java` & `UserRepository.java` | استعلامات البحث عن الموظفين والمستخدمين. |
| `employees/CreateEmployeeRequest.java` & `UpdateEmployeeRequest.java` | DTOs لإنشاء وتحديث بيانات الموظف. |
| `employees/EmployeeService.java` & `EmployeeController.java` | منطق وواجهات CRUD للموظفين والأقسام والمسميات. |
| `permissions/Permission.java` & `PermissionRepository.java` | تعريف الصلاحيات في النظام. |
| `permissions/UserPermission.java` & `UserPermissionRepository.java` | ربط الصلاحيات بالمستخدمين. |
| `permissions/PermissionController.java` | عرض وتحديث صلاحيات أي مستخدم. |

#### الجلسات والـ QR والحضور (`sessions` & `attendance`)
| الملف | الوظيفة |
|---|---|
| `sessions/AttendanceSession.java` & `SessionRepository.java` | كيان ومستودع جلسات الحضور (`CREATED`, `ACTIVE`, `PAUSED`, `CLOSED`). |
| `sessions/QrToken.java` & `QrTokenRepository.java` | تخزين رموز QR الصادرة وإبطال الرموز السابقة عند التدوير. |
| `sessions/QrUsedNonce.java` & `QrUsedNonceRepository.java` | سجل الـ Nonces المستهلكة لمنع إعادة استخدام نفس الرمز. |
| `sessions/QrService.java` | توليد وتوقيع رموز QR (بوضع `CHECK_IN` أو `CHECK_OUT`) والتحقق منها. |
| `sessions/SessionService.java` & `SessionController.java` | إدارة دورة حياة الجلسة وتوليد QR عبر `/api/sessions`. |
| `attendance/AttendanceRecord.java` & `AttendanceRecordRepository.java` | السجل اليومي لحضور الموظف وحسابات التأخير والانصراف. |
| `attendance/AttendanceEvent.java` & `AttendanceEventRepository.java` | سجل أحداث الدخول والخروج الخام (`CHECK_IN`, `CHECK_OUT`). |
| `attendance/AttendanceCalculationEngine.java` | محرك حساب حالة الحضور والتأخير والخروج المبكر والوقت الإضافي. |
| `attendance/AttendanceService.java` & `AttendanceController.java` | معالجة مسح الـ QR، استعراض السجلات، والتصحيح اليدوي. |

#### الجداول الزمنية، العطلات، الإجازات، التحذيرات، التقارير، الإعدادات، التدقيق، والإشعارات
| الملف | الوظيفة |
|---|---|
| `schedules/WorkSchedule.java`, `ScheduleDay.java`, `EmployeeSchedule.java`, `*Repository.java`, `ScheduleService.java` | إدارة جداول العمل الأسبوعية وأيام الدوام وربطها بالموظفين. |
| `holidays/Holiday.java`, `HolidayRepository.java`, `HolidayController.java` | إدارة العطلات الرسمية. |
| `leaves/LeaveType.java`, `LeaveRequest.java`, `AbsenceAllowance.java`, `*Repository.java`, `LeaveService.java`, `LeaveController.java` | إدارة أنواع الإجازات، تقديم الطلبات، ومراجعتها (قبول/رفض) ورصيد الغياب. |
| `warnings/Warning.java`, `WarningRepository.java`, `WarningService.java`, `WarningController.java` | إصدار وإدارة الإنذارات التلقائية واليدوية. |
| `reports/ReportService.java` & `ReportController.java` | إحصائيات لوحة التحكم اليومية وتصدير تقارير CSV. |
| `settings/SystemSetting.java`, `SystemSettingRepository.java`, `SystemSettingController.java` | قراءة وتحديث إعدادات النظام ديناميكياً. |
| `audit/AuditLog.java`, `AuditLogRepository.java`, `AuditService.java`, `AuditLogController.java` | تسجيل ومتابعة جميع العمليات الإدارية والأمنية في سجل التدقيق. |
| `notifications/Notification.java`, `NotificationRecipient.java`, `*Repository.java`, `NotificationService.java` | إدارة إشعارات النظام للمستخدمين. |

---

### 3. تطبيق سطح المكتب (`employee-attendance-java/desktop`)

| الملف | الوظيفة |
|---|---|
| `desktop/pom.xml` | تبعيات JavaFX 21، Jackson، وZXing لتوليد صور QR. |
| `DesktopApplicationLauncher.java` | نقطة التشغيل الرئيسية لتوافق JavaFX مع JAR. |
| `DesktopApplication.java` | تهيئة نافذة JavaFX وتطبيق ثيم `app.css`. |
| `api/ApiClient.java` | عميل HTTP غير متزامن مع تجديد تلقائي للتوكن عند انتهاء الصلاحية (`401`). |
| `api/AuthManager.java` | حفظ حالة الجلسة والتوكن وصلاحيات المدير في الذاكرة. |
| `model/*Dto.java` | كلاسات نقل البيانات (`EmployeeDto`, `AttendanceRecordDto`, `SessionDto`, `LeaveRequestDto`, `WarningDto`, `DepartmentDto`, `JobTitleDto`, `PermissionDto`). |
| `util/AlertHelper.java` | نوافذ التنبيه والتأكيد والأخطاء الموحدة. |
| `util/QrGenerator.java` | تحويل نص توكن الـ QR إلى صورة JavaFX باستخدام ZXing. |
| `views/LoginView.java` | شاشة تسجيل الدخول وتحديد رابط الخادم. |
| `views/MainShellView.java` | الإطار الرئيسي والقائمة الجانبية للتنقل بين الشاشات. |
| `views/DashboardView.java` | لوحة التحكم الرئيسية (إحصائيات 3×2، نسبة الحضور، اختصارات سريعة، وجدول الحضور المباشر). |
| `views/LiveSessionView.java` | كشك الـ QR المباشر مع التبديل بين **QR الدخول** و**QR الخروج** وتدوير كل 15 ثانية. |
| `views/EmployeesView.java` | إدارة الموظفين، إضافة موظف جديد، والبحث والفلترة. |
| `views/AttendanceView.java` | عرض سجلات الحضور والغياب والفلترة والتصحيح اليدوي. |
| `views/LeavesView.java` | مراجعة طلبات الإجازات والخروج والموافقة/الرفض. |
| `views/WarningsView.java` | عرض التحذيرات وإصدار وتحديث حالة الإنذارات. |
| `views/ReportsView.java` | تصدير تقارير الحضور بصيغة CSV. |
| `views/SettingsView.java` | تعديل إعدادات النظام المخزنة في قاعدة البيانات. |
| `views/AuditLogsView.java` | عرض سجل التدقيق والعمليات الإدارية. |
| `src/main/resources/styles/app.css` | ملف التصميم الكامل بثيم **Midnight Cyan-Emerald**. |

---

### 4. بوابة الموظفين والـ API (`employee-attendance-web`)

| الملف | الوظيفة |
|---|---|
| `package.json` | تبعيات Next.js 14، React 18، Tailwind CSS، `html5-qrcode`، `pg`، `bcryptjs`، و`jose`. |
| `.env.example` | قالب متغيرات البيئة للنشر على Vercel (`DATABASE_URL`, `JWT_SECRET`, `QR_SIGNING_SECRET`). |
| `src/app/layout.tsx` & `globals.css` | الهيكل العام للموقع بالعربية (`dir="rtl"`) والتنسيق الزجاجي الداكن. |
| `src/components/Navbar.tsx` | شريط التنقل العلوي لبوابة الموظفين. |
| `src/lib/api.ts` | دوال الاتصال بالـ API وإدارة جلسة الموظف في `localStorage`. |
| `src/lib/server/db.ts` | مجمع اتصالات PostgreSQL (`pg.Pool`) ودعم المعاملات (`withTransaction`). |
| `src/lib/server/auth.ts` | توقيع والتحقق من JWT الموظف وتوكن QR الجافا عبر `jose`. |
| `src/app/login/page.tsx` | صفحة تسجيل دخول الموظف (باسم المستخدم أو كود الموظف). |
| `src/app/scanner/page.tsx` | صفحة مسح الـ QR بالكاميرا مع إيقاف فوري عند القراءة ونافذة تأكيد (موافق / رفض). |
| `src/app/my-attendance/page.tsx` | صفحة عرض سجل حضور وانصراف الموظف وتأخيراته. |
| `src/app/my-leaves/page.tsx` | صفحة تقديم طلبات الإجازة ومتابعة حالتها. |
| `src/app/api/auth/login/route.ts` | مسار Node.js لتسجيل دخول الموظف من Neon PostgreSQL. |
| `src/app/api/attendance/scan/route.ts` | مسار Node.js لمعاينة (`preview`) وتأكيد (`confirm`) مسح الـ QR في قاعدة البيانات. |
| `src/app/api/attendance/route.ts` | مسار Node.js لجلب سجل حضور الموظف. |
| `src/app/api/leaves/types/route.ts` | مسار Node.js لجلب أنواع الإجازات النشطة. |
| `src/app/api/leaves/route.ts` | مسار Node.js لجلب وتقديم طلبات الإجازات. |
