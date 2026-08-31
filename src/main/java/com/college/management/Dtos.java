package com.college.management;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

final class Dtos {

    private Dtos() {
    }

    static class RegisterForm {

        @NotBlank
        private String firstName;

        @NotBlank
        private String lastName;

        @NotBlank
        @Email
        private String email;

        @NotBlank
        @Size(min = 6)
        private String password;

        private Role role = Role.STUDENT;

        public String getFirstName() {
            return firstName;
        }

        public void setFirstName(String firstName) {
            this.firstName = firstName;
        }

        public String getLastName() {
            return lastName;
        }

        public void setLastName(String lastName) {
            this.lastName = lastName;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }

        public Role getRole() {
            return role;
        }

        public void setRole(Role role) {
            this.role = role;
        }
    }

    static class OtpVerifyForm {

        @NotBlank
        @Email
        private String email;

        @NotBlank
        @Size(min = 6, max = 6)
        private String otp;

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getOtp() {
            return otp;
        }

        public void setOtp(String otp) {
            this.otp = otp;
        }
    }


    static class StudentForm {

        @NotBlank
        private String fullName;

        @NotBlank
        private String enrollmentNo;

        @NotBlank
        @Email
        private String email;

        @NotBlank
        private String department;

        @NotNull
        @Min(1)
        @Max(12)
        private Integer semester;

        @NotBlank
        private String username;

        @NotBlank
        @Size(min = 6)
        private String password;

        public String getFullName() {
            return fullName;
        }

        public void setFullName(String fullName) {
            this.fullName = fullName;
        }

        public String getEnrollmentNo() {
            return enrollmentNo;
        }

        public void setEnrollmentNo(String enrollmentNo) {
            this.enrollmentNo = enrollmentNo;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getDepartment() {
            return department;
        }

        public void setDepartment(String department) {
            this.department = department;
        }

        public Integer getSemester() {
            return semester;
        }

        public void setSemester(Integer semester) {
            this.semester = semester;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }
    }

    static class FacultyForm {

        @NotBlank
        private String fullName;

        @NotBlank
        private String employeeNo;

        @NotBlank
        @Email
        private String email;

        @NotBlank
        private String department;

        @NotBlank
        private String username;

        @NotBlank
        @Size(min = 6)
        private String password;

        public String getFullName() {
            return fullName;
        }

        public void setFullName(String fullName) {
            this.fullName = fullName;
        }

        public String getEmployeeNo() {
            return employeeNo;
        }

        public void setEmployeeNo(String employeeNo) {
            this.employeeNo = employeeNo;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getDepartment() {
            return department;
        }

        public void setDepartment(String department) {
            this.department = department;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }
    }

    static class CourseForm {

        @NotBlank
        private String code;

        @NotBlank
        private String title;

        @NotBlank
        private String department;

        @NotNull
        @Min(1)
        @Max(8)
        private Integer credits;

        @NotBlank
        private String facultyId;

        public String getCode() {
            return code;
        }

        public void setCode(String code) {
            this.code = code;
        }

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }

        public String getDepartment() {
            return department;
        }

        public void setDepartment(String department) {
            this.department = department;
        }

        public Integer getCredits() {
            return credits;
        }

        public void setCredits(Integer credits) {
            this.credits = credits;
        }

        public String getFacultyId() {
            return facultyId;
        }

        public void setFacultyId(String facultyId) {
            this.facultyId = facultyId;
        }
    }

    record AdminDashboard(
            long studentCount,
            long facultyCount,
            long courseCount,
            long attendanceCount,
            long resultCount,
            List<CourseSummary> courses
    ) {
    }

    record StudentSummary(
            String id,
            String fullName,
            String email,
            String department,
            Integer semester,
            String enrollmentNo,
            String username,
            int assignedCourses
    ) {
    }

    record FacultySummary(
            String id,
            String fullName,
            String email,
            String department,
            String employeeNo,
            String username,
            int assignedCourses
    ) {
    }

    record CourseSummary(
            String id,
            String code,
            String title,
            String department,
            Integer credits,
            String facultyName,
            int studentCount
    ) {
    }

    record StudentRosterEntry(
            String studentId,
            String studentName,
            String enrollmentNo,
            Integer semester,
            double attendanceRate,
            double averageScore
    ) {
    }

    record CourseEnrollmentData(
            Course course,
            String facultyName,
            List<StudentRosterEntry> enrolledStudents,
            List<StudentSummary> availableStudents
    ) {
    }

    record AttendanceSummaryRow(
            String courseCode,
            String courseTitle,
            String studentName,
            String enrollmentNo,
            long recordedSessions,
            long presentCount,
            long lateCount,
            double attendanceRate
    ) {
    }

    record ResultSummaryRow(
            String courseCode,
            String courseTitle,
            String studentName,
            String enrollmentNo,
            long assessmentCount,
            double averageScore
    ) {
    }

    record DepartmentSnapshot(
            String department,
            long studentCount,
            long facultyCount,
            long courseCount
    ) {
    }

    record FacultyWorkload(
            String facultyName,
            String department,
            int courseCount,
            int assignedStudents
    ) {
    }

    record RiskAlert(
            String studentName,
            String enrollmentNo,
            String courseCode,
            double attendanceRate,
            double averageScore
    ) {
    }

    record FacultyCourseCard(
            String id,
            String code,
            String title,
            String department,
            int studentCount,
            long attendanceEntries,
            long resultEntries
    ) {
    }

    record FacultyCourseData(
            Course course,
            List<StudentRosterEntry> roster
    ) {
    }

    record AttendanceCaptureRow(
            String studentId,
            String studentName,
            String enrollmentNo,
            AttendanceStatus status
    ) {
    }

    record RecentAttendanceRow(
            LocalDate attendanceDate,
            long presentCount,
            long totalCount,
            double attendanceRate
    ) {
    }

    record AssessmentSummary(
            String assessmentName,
            long submissions,
            double averageScore
    ) {
    }

    record StudentCourseProgress(
            String courseCode,
            String courseTitle,
            String facultyName,
            double attendanceRate,
            double averageScore
    ) {
    }

    record StudentDashboardData(
            Student student,
            List<StudentCourseProgress> courses,
            double overallAttendanceRate,
            double overallAverageScore,
            long assessmentCount
    ) {
    }

    record StudentAttendanceHistory(
            String courseCode,
            String courseTitle,
            LocalDate attendanceDate,
            AttendanceStatus status
    ) {
    }

    record StudentResultHistory(
            String courseCode,
            String courseTitle,
            String assessmentName,
            double marksObtained,
            double maxMarks,
            double percentage
    ) {
    }
}
