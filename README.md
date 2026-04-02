# College Management System

A role-based college management starter built with Spring Boot, Thymeleaf, Spring Security, and MongoDB.

## Modules

- Admin: add students, manage faculty and courses, track attendance, view results, and generate reports.
- Faculty: view assigned courses, take attendance, upload marks, and review course rosters.
- Student: view profile details, attendance history, and result summaries.

## Tech Stack

- Java 21
- Spring Boot 3
- Spring Security
- Spring Data MongoDB
- Thymeleaf
- MongoDB

## Run Locally

1. Start MongoDB on `mongodb://localhost:27017`.
2. From the project root, run:

```bash
mvn spring-boot:run
```

3. Open `http://localhost:8080`.

You can override the database URI with `MONGODB_URI`.

## Demo Credentials

- Admin: `admin` / `admin123`
- Faculty: `faculty.alice` / `faculty123`
- Student: `student.priya` / `student123`
