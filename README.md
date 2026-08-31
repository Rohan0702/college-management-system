# 🎓 College Management System

A production-ready, role-based College Management System built with **Spring Boot 3**, **Spring Security**, **MongoDB Atlas**, **Thymeleaf**, and real-time **Email OTP Authentication**.

---

## 🌟 Key Features

### 🔐 1. Email-Based OTP Authentication
- **User Self-Registration**: Register as Admin, Faculty, or Student with real-time 6-digit OTP delivery to your email.
- **Account Verification**: Enter OTP code sent via Gmail SMTP to activate your account.
- **Resend OTP**: Request new OTP verification codes anytime.
- **REST API Support**: Exposes `/api/auth/register`, `/api/auth/verify-otp`, `/api/auth/resend-otp` for headless/mobile integrations.

### 🛡️ 2. Admin Workspace
- **Faculty Management**: Create new Faculty (Teacher) accounts directly (auto-activated) and edit existing teacher details (Name, Employee No, Email, Department, Credentials).
- **Student Management**: Create new Student accounts directly and edit existing student details (Name, Enrollment No, Email, Department, Semester, Credentials).
- **Course & Roster Management**: Create courses, assign faculty members, and enroll students.
- **Reports & Analytics**: View overall college stats, department distributions, attendance rates, and grade averages.

### 👨‍🏫 3. Faculty Dashboard
- **Assigned Courses**: View all courses taught by the faculty member.
- **Attendance Capture**: Record daily attendance for enrolled students (Present, Absent, Late).
- **Marks Upload**: Enter assessment marks (Quizzes, Midterms, Assignments).
- **Roster Overview**: Monitor student performance and attendance percentages.

### 🎓 4. Student Dashboard
- **Academic Summary**: Track overall attendance percentage and average test scores.
- **Attendance History**: Detailed log of class sessions attended.
- **Result Log**: View scores across all completed course assessments.

---

## 🛠️ Technology Stack

- **Backend**: Java 21, Spring Boot 3.4.4
- **Security**: Spring Security (BCrypt password encoding, Role-based authorization)
- **Database**: MongoDB Atlas (Spring Data MongoDB)
- **Email Service**: Spring Boot Mail (`JavaMailSender` via Gmail SMTP)
- **Frontend**: Thymeleaf, Vanilla CSS, HTML5

---

## ⚙️ Configuration

Database and email settings are configured in `src/main/resources/application.properties`:

```properties
server.port=8080

# MongoDB Connection
spring.data.mongodb.uri=${MONGODB_URI:mongodb://127.0.0.1:27017/college_management_system}
spring.data.mongodb.auto-index-creation=true

# Thymeleaf
spring.thymeleaf.cache=false

# Gmail SMTP Configuration for OTP Verification
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=your-email@gmail.com
spring.mail.password=your-app-password
spring.mail.properties.mail.smtp.auth=true
spring.mail.properties.mail.smtp.starttls.enable=true
```

---

## 🚀 How to Run the Application

### 📋 Prerequisites
1. **Java 21 JDK** (Verify with `java -version`)
2. **Maven 3.8+** (Verify with `mvn -version`)

---

### 🏃 Step-by-Step Launch Instructions

1. **Clone or Open Project Directory**:
   ```bash
   cd "d:\highproject\college management system"
   ```

2. **Build and Run the Application**:
   Run the following command in terminal:
   ```bash
   mvn spring-boot:run
   ```

3. **Access Web Application**:
   Open your browser and navigate to:
   ```text
   http://localhost:8080
   ```

---

## 📖 User Guide & Access Flow

### 1. Register a New Account
1. Open `http://localhost:8080/register`.
2. Fill in First Name, Last Name, Email, Password, and select your Role (**Student**, **Faculty**, or **Admin**).
3. Submit the form. A **6-digit OTP** will be dispatched to your email address.

### 2. Verify OTP & Activate
1. You will be redirected to `http://localhost:8080/verify-otp`.
2. Enter the 6-digit OTP code received in your inbox and click **Verify & Activate Account**.

### 3. Log In & Use Dashboard
1. Go to `http://localhost:8080/login`.
2. Enter your registered Email Address and Password.
3. You will be automatically redirected to your role's dashboard:
   - **Admin**: `http://localhost:8080/admin/dashboard`
   - **Faculty**: `http://localhost:8080/faculty/dashboard`
   - **Student**: `http://localhost:8080/student/dashboard`

---

## 📡 REST API Reference

| Endpoint | Method | Payload / Params | Description |
| :--- | :--- | :--- | :--- |
| `/api/auth/register` | `POST` | `{ "firstName": "...", "lastName": "...", "email": "...", "password": "...", "role": "STUDENT" }` | Registers user & sends OTP email |
| `/api/auth/verify-otp` | `POST` | `{ "email": "...", "otp": "123456" }` | Validates OTP & activates account |
| `/api/auth/resend-otp` | `POST` | `{ "email": "..." }` | Regenerates & resends 6-digit OTP |
| `/api/auth/test-get-otp` | `GET` | `?email=user@college.edu` | Returns active OTP (Dev helper) |
