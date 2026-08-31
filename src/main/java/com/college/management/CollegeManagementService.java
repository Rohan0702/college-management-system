package com.college.management;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
class CollegeManagementService {

    private final MongoTemplate mongoTemplate;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final SecureRandom random = new SecureRandom();

    CollegeManagementService(MongoTemplate mongoTemplate, PasswordEncoder passwordEncoder, EmailService emailService) {
        this.mongoTemplate = mongoTemplate;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }

    void registerUser(Dtos.RegisterForm form) {
        String emailLower = form.getEmail().trim().toLowerCase(Locale.ROOT);

        AppUser existingUser = mongoTemplate.findOne(
                Query.query(new Criteria().orOperator(
                        Criteria.where("username").is(emailLower),
                        Criteria.where("email").is(emailLower)
                )),
                AppUser.class
        );

        if (existingUser != null) {
            if (existingUser.isVerified()) {
                throw new IllegalArgumentException("This email is already registered.");
            } else {
                mongoTemplate.remove(existingUser);
            }
        }

        String otp = String.format("%06d", random.nextInt(1000000));
        String hashedPassword = passwordEncoder.encode(form.getPassword());

        AppUser user = new AppUser();
        user.setFirstName(form.getFirstName().trim());
        user.setLastName(form.getLastName().trim());
        user.setEmail(emailLower);
        user.setUsername(emailLower);
        user.setPassword(hashedPassword);
        user.setRole(form.getRole() != null ? form.getRole() : Role.STUDENT);
        user.setDisplayName(user.getFirstName() + " " + user.getLastName());
        user.setOtp(otp);
        user.setOtpExpire(System.currentTimeMillis() + 10 * 60 * 1000);
        user.setVerified(false);

        if (user.getRole() == Role.STUDENT) {
            Student student = new Student();
            student.setFullName(user.getDisplayName());
            student.setEmail(emailLower);
            student.setEnrollmentNo("STU" + System.currentTimeMillis() % 10000);
            student.setDepartment("General");
            student.setSemester(1);
            mongoTemplate.save(student);
            user.setProfileId(student.getId());
        } else if (user.getRole() == Role.FACULTY) {
            Faculty faculty = new Faculty();
            faculty.setFullName(user.getDisplayName());
            faculty.setEmail(emailLower);
            faculty.setEmployeeNo("FAC" + System.currentTimeMillis() % 10000);
            faculty.setDepartment("General");
            mongoTemplate.save(faculty);
            user.setProfileId(faculty.getId());
        }

        mongoTemplate.save(user);
        emailService.sendOtp(emailLower, otp);
    }

    void verifyOtp(String email, String otp) {
        if (email == null || otp == null || otp.isBlank()) {
            throw new IllegalArgumentException("Email and OTP code are required.");
        }

        String emailLower = email.trim().toLowerCase(Locale.ROOT);
        AppUser user = mongoTemplate.findOne(
                Query.query(new Criteria().orOperator(
                        Criteria.where("username").is(emailLower),
                        Criteria.where("email").is(emailLower)
                )),
                AppUser.class
        );

        if (user == null) {
            throw new IllegalArgumentException("User not found.");
        }

        if (!otp.trim().equals(user.getOtp())) {
            throw new IllegalArgumentException("Invalid OTP code.");
        }

        if (user.getOtpExpire() != null && System.currentTimeMillis() > user.getOtpExpire()) {
            throw new IllegalArgumentException("OTP has expired. Please request a new code.");
        }

        user.setVerified(true);
        user.setOtp(null);
        user.setOtpExpire(null);
        mongoTemplate.save(user);
    }

    void resendOtp(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email is required.");
        }

        String emailLower = email.trim().toLowerCase(Locale.ROOT);
        AppUser user = mongoTemplate.findOne(
                Query.query(new Criteria().orOperator(
                        Criteria.where("username").is(emailLower),
                        Criteria.where("email").is(emailLower)
                )),
                AppUser.class
        );

        if (user == null) {
            throw new IllegalArgumentException("User not found.");
        }

        String otp = String.format("%06d", random.nextInt(1000000));
        user.setOtp(otp);
        user.setOtpExpire(System.currentTimeMillis() + 10 * 60 * 1000);
        mongoTemplate.save(user);

        emailService.sendOtp(emailLower, otp);
    }

    AppUser getUserByUsername(String username) {
        String cleanUsername = username.trim().toLowerCase(Locale.ROOT);
        AppUser user = mongoTemplate.findOne(
                Query.query(new Criteria().orOperator(
                        Criteria.where("username").is(cleanUsername),
                        Criteria.where("email").is(cleanUsername)
                )),
                AppUser.class
        );
        if (user == null) {
            throw new IllegalArgumentException("Authenticated user could not be resolved.");
        }
        return user;
    }


    Dtos.AdminDashboard getAdminDashboard() {
        return new Dtos.AdminDashboard(
                countAll(Student.class),
                countAll(Faculty.class),
                countAll(Course.class),
                countAll(AttendanceRecord.class),
                countAll(ResultRecord.class),
                getCourseSummaries()
        );
    }

    List<Dtos.StudentSummary> getStudentSummaries() {
        Map<String, Long> courseCounts = buildStudentCourseCounts();
        Map<String, AppUser> usersByProfile = getUsersByProfile(Role.STUDENT);

        return allStudents().stream()
                .sorted(Comparator.comparing(Student::getFullName, String.CASE_INSENSITIVE_ORDER))
                .map(student -> new Dtos.StudentSummary(
                        student.getId(),
                        student.getFullName(),
                        student.getEmail(),
                        student.getDepartment(),
                        student.getSemester(),
                        student.getEnrollmentNo(),
                        usersByProfile.containsKey(student.getId()) ? usersByProfile.get(student.getId()).getUsername() : "N/A",
                        courseCounts.getOrDefault(student.getId(), 0L).intValue()
                ))
                .toList();
    }

    void createStudent(Dtos.StudentForm form) {
        validateUniqueStudent(form.getEnrollmentNo(), form.getEmail(), form.getUsername());

        Student student = new Student();
        student.setFullName(form.getFullName().trim());
        student.setEnrollmentNo(form.getEnrollmentNo().trim().toUpperCase(Locale.ROOT));
        student.setEmail(form.getEmail().trim().toLowerCase(Locale.ROOT));
        student.setDepartment(form.getDepartment().trim());
        student.setSemester(form.getSemester());
        mongoTemplate.save(student);

        AppUser user = new AppUser();
        user.setUsername(form.getUsername().trim());
        user.setEmail(student.getEmail());
        user.setPassword(passwordEncoder.encode(form.getPassword()));
        user.setRole(Role.STUDENT);
        user.setProfileId(student.getId());
        user.setDisplayName(student.getFullName());
        user.setVerified(true);
        mongoTemplate.save(user);
    }

    Dtos.StudentForm getStudentFormById(String id) {
        Student student = mongoTemplate.findById(id, Student.class);
        if (student == null) {
            throw new IllegalArgumentException("Student not found.");
        }
        AppUser user = mongoTemplate.findOne(Query.query(Criteria.where("profileId").is(id)), AppUser.class);
        Dtos.StudentForm form = new Dtos.StudentForm();
        form.setFullName(student.getFullName());
        form.setEnrollmentNo(student.getEnrollmentNo());
        form.setEmail(student.getEmail());
        form.setDepartment(student.getDepartment());
        form.setSemester(student.getSemester());
        form.setUsername(user != null ? user.getUsername() : student.getEmail());
        return form;
    }

    void updateStudent(String id, Dtos.StudentForm form) {
        Student student = mongoTemplate.findById(id, Student.class);
        if (student == null) {
            throw new IllegalArgumentException("Student not found.");
        }

        student.setFullName(form.getFullName().trim());
        student.setEnrollmentNo(form.getEnrollmentNo().trim().toUpperCase(Locale.ROOT));
        student.setEmail(form.getEmail().trim().toLowerCase(Locale.ROOT));
        student.setDepartment(form.getDepartment().trim());
        student.setSemester(form.getSemester());
        mongoTemplate.save(student);

        AppUser user = mongoTemplate.findOne(Query.query(Criteria.where("profileId").is(id)), AppUser.class);
        if (user != null) {
            user.setDisplayName(student.getFullName());
            user.setEmail(student.getEmail());
            if (form.getUsername() != null && !form.getUsername().isBlank()) {
                user.setUsername(form.getUsername().trim());
            }
            if (form.getPassword() != null && !form.getPassword().isBlank()) {
                user.setPassword(passwordEncoder.encode(form.getPassword()));
            }
            mongoTemplate.save(user);
        }
    }

    List<Dtos.FacultySummary> getFacultySummaries() {
        Map<String, AppUser> usersByProfile = getUsersByProfile(Role.FACULTY);

        return allFaculty().stream()
                .sorted(Comparator.comparing(Faculty::getFullName, String.CASE_INSENSITIVE_ORDER))
                .map(faculty -> new Dtos.FacultySummary(
                        faculty.getId(),
                        faculty.getFullName(),
                        faculty.getEmail(),
                        faculty.getDepartment(),
                        faculty.getEmployeeNo(),
                        usersByProfile.containsKey(faculty.getId()) ? usersByProfile.get(faculty.getId()).getUsername() : "N/A",
                        findCoursesByFaculty(faculty.getId()).size()
                ))
                .toList();
    }

    void createFaculty(Dtos.FacultyForm form) {
        validateUniqueFaculty(form.getEmployeeNo(), form.getEmail(), form.getUsername());

        Faculty faculty = new Faculty();
        faculty.setFullName(form.getFullName().trim());
        faculty.setEmployeeNo(form.getEmployeeNo().trim().toUpperCase(Locale.ROOT));
        faculty.setEmail(form.getEmail().trim().toLowerCase(Locale.ROOT));
        faculty.setDepartment(form.getDepartment().trim());
        mongoTemplate.save(faculty);

        AppUser user = new AppUser();
        user.setUsername(form.getUsername().trim());
        user.setEmail(faculty.getEmail());
        user.setPassword(passwordEncoder.encode(form.getPassword()));
        user.setRole(Role.FACULTY);
        user.setProfileId(faculty.getId());
        user.setDisplayName(faculty.getFullName());
        user.setVerified(true);
        mongoTemplate.save(user);
    }

    Dtos.FacultyForm getFacultyFormById(String id) {
        Faculty faculty = mongoTemplate.findById(id, Faculty.class);
        if (faculty == null) {
            throw new IllegalArgumentException("Faculty not found.");
        }
        AppUser user = mongoTemplate.findOne(Query.query(Criteria.where("profileId").is(id)), AppUser.class);
        Dtos.FacultyForm form = new Dtos.FacultyForm();
        form.setFullName(faculty.getFullName());
        form.setEmployeeNo(faculty.getEmployeeNo());
        form.setEmail(faculty.getEmail());
        form.setDepartment(faculty.getDepartment());
        form.setUsername(user != null ? user.getUsername() : faculty.getEmail());
        return form;
    }

    void updateFaculty(String id, Dtos.FacultyForm form) {
        Faculty faculty = mongoTemplate.findById(id, Faculty.class);
        if (faculty == null) {
            throw new IllegalArgumentException("Faculty not found.");
        }

        faculty.setFullName(form.getFullName().trim());
        faculty.setEmployeeNo(form.getEmployeeNo().trim().toUpperCase(Locale.ROOT));
        faculty.setEmail(form.getEmail().trim().toLowerCase(Locale.ROOT));
        faculty.setDepartment(form.getDepartment().trim());
        mongoTemplate.save(faculty);

        AppUser user = mongoTemplate.findOne(Query.query(Criteria.where("profileId").is(id)), AppUser.class);
        if (user != null) {
            user.setDisplayName(faculty.getFullName());
            user.setEmail(faculty.getEmail());
            if (form.getUsername() != null && !form.getUsername().isBlank()) {
                user.setUsername(form.getUsername().trim());
            }
            if (form.getPassword() != null && !form.getPassword().isBlank()) {
                user.setPassword(passwordEncoder.encode(form.getPassword()));
            }
            mongoTemplate.save(user);
        }
    }


    List<Dtos.CourseSummary> getCourseSummaries() {
        Map<String, Faculty> facultyMap = allFaculty().stream()
                .collect(Collectors.toMap(Faculty::getId, faculty -> faculty));

        return allCourses().stream()
                .sorted(Comparator.comparing(Course::getCode, String.CASE_INSENSITIVE_ORDER))
                .map(course -> new Dtos.CourseSummary(
                        course.getId(),
                        course.getCode(),
                        course.getTitle(),
                        course.getDepartment(),
                        course.getCredits(),
                        facultyMap.containsKey(course.getFacultyId()) ? facultyMap.get(course.getFacultyId()).getFullName() : "Unassigned",
                        course.getStudentIds().size()
                ))
                .toList();
    }

    void createCourse(Dtos.CourseForm form) {
        if (existsIgnoreCase("code", form.getCode(), Course.class)) {
            throw new IllegalArgumentException("Course code already exists.");
        }

        if (mongoTemplate.findById(form.getFacultyId(), Faculty.class) == null) {
            throw new IllegalArgumentException("Selected faculty does not exist.");
        }

        Course course = new Course();
        course.setCode(form.getCode().trim().toUpperCase(Locale.ROOT));
        course.setTitle(form.getTitle().trim());
        course.setDepartment(form.getDepartment().trim());
        course.setCredits(form.getCredits());
        course.setFacultyId(form.getFacultyId());
        course.setStudentIds(new ArrayList<>());
        mongoTemplate.save(course);
    }

    Dtos.CourseEnrollmentData getCourseEnrollmentData(String courseId) {
        Course course = getCourse(courseId);
        Map<String, Student> studentMap = allStudents().stream()
                .collect(Collectors.toMap(Student::getId, student -> student));
        Map<String, List<AttendanceRecord>> attendanceByKey = groupAttendanceByKey(findAttendanceByCourse(courseId));
        Map<String, List<ResultRecord>> resultsByKey = groupResultsByKey(findResultsByCourse(courseId));

        List<Dtos.StudentRosterEntry> enrolledStudents = course.getStudentIds().stream()
                .map(studentMap::get)
                .filter(student -> student != null)
                .sorted(Comparator.comparing(Student::getFullName, String.CASE_INSENSITIVE_ORDER))
                .map(student -> new Dtos.StudentRosterEntry(
                        student.getId(),
                        student.getFullName(),
                        student.getEnrollmentNo(),
                        student.getSemester(),
                        attendanceRate(attendanceByKey.get(pairKey(courseId, student.getId()))),
                        averageScore(resultsByKey.get(pairKey(courseId, student.getId())))
                ))
                .toList();

        List<Dtos.StudentSummary> availableStudents = getStudentSummaries().stream()
                .filter(student -> !course.getStudentIds().contains(student.id()))
                .toList();

        Faculty faculty = mongoTemplate.findById(course.getFacultyId(), Faculty.class);
        return new Dtos.CourseEnrollmentData(
                course,
                faculty != null ? faculty.getFullName() : "Unassigned",
                enrolledStudents,
                availableStudents
        );
    }

    void enrollStudent(String courseId, String studentId) {
        Course course = getCourse(courseId);
        if (mongoTemplate.findById(studentId, Student.class) == null) {
            throw new IllegalArgumentException("Student does not exist.");
        }

        if (!course.getStudentIds().contains(studentId)) {
            course.getStudentIds().add(studentId);
            mongoTemplate.save(course);
        }
    }

    List<Dtos.AttendanceSummaryRow> getAttendanceSummaries() {
        Map<String, Student> studentMap = allStudents().stream()
                .collect(Collectors.toMap(Student::getId, student -> student));
        Map<String, List<AttendanceRecord>> attendanceByKey = groupAttendanceByKey(allAttendance());

        List<Dtos.AttendanceSummaryRow> rows = new ArrayList<>();
        for (Course course : allCourses()) {
            for (String studentId : course.getStudentIds()) {
                Student student = studentMap.get(studentId);
                if (student == null) {
                    continue;
                }

                List<AttendanceRecord> records = attendanceByKey.getOrDefault(pairKey(course.getId(), studentId), List.of());
                long presentCount = records.stream().filter(record -> record.getStatus() == AttendanceStatus.PRESENT).count();
                long lateCount = records.stream().filter(record -> record.getStatus() == AttendanceStatus.LATE).count();

                rows.add(new Dtos.AttendanceSummaryRow(
                        course.getCode(),
                        course.getTitle(),
                        student.getFullName(),
                        student.getEnrollmentNo(),
                        records.size(),
                        presentCount,
                        lateCount,
                        attendanceRate(records)
                ));
            }
        }

        return rows.stream()
                .sorted(Comparator.comparing(Dtos.AttendanceSummaryRow::courseCode)
                        .thenComparing(Dtos.AttendanceSummaryRow::studentName))
                .toList();
    }

    List<Dtos.ResultSummaryRow> getResultSummaries() {
        Map<String, Student> studentMap = allStudents().stream()
                .collect(Collectors.toMap(Student::getId, student -> student));
        Map<String, List<ResultRecord>> resultsByKey = groupResultsByKey(allResults());

        List<Dtos.ResultSummaryRow> rows = new ArrayList<>();
        for (Course course : allCourses()) {
            for (String studentId : course.getStudentIds()) {
                Student student = studentMap.get(studentId);
                if (student == null) {
                    continue;
                }

                List<ResultRecord> records = resultsByKey.getOrDefault(pairKey(course.getId(), studentId), List.of());
                rows.add(new Dtos.ResultSummaryRow(
                        course.getCode(),
                        course.getTitle(),
                        student.getFullName(),
                        student.getEnrollmentNo(),
                        records.size(),
                        averageScore(records)
                ));
            }
        }

        return rows.stream()
                .sorted(Comparator.comparing(Dtos.ResultSummaryRow::courseCode)
                        .thenComparing(Dtos.ResultSummaryRow::studentName))
                .toList();
    }

    List<Dtos.DepartmentSnapshot> getDepartmentSnapshots() {
        List<Student> students = allStudents();
        List<Faculty> facultyMembers = allFaculty();
        List<Course> courses = allCourses();

        TreeSet<String> departments = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        students.stream().map(Student::getDepartment).forEach(departments::add);
        facultyMembers.stream().map(Faculty::getDepartment).forEach(departments::add);
        courses.stream().map(Course::getDepartment).forEach(departments::add);

        return departments.stream()
                .map(department -> new Dtos.DepartmentSnapshot(
                        department,
                        students.stream().filter(student -> department.equalsIgnoreCase(student.getDepartment())).count(),
                        facultyMembers.stream().filter(faculty -> department.equalsIgnoreCase(faculty.getDepartment())).count(),
                        courses.stream().filter(course -> department.equalsIgnoreCase(course.getDepartment())).count()
                ))
                .toList();
    }

    List<Dtos.FacultyWorkload> getFacultyWorkloads() {
        return allFaculty().stream()
                .sorted(Comparator.comparing(Faculty::getFullName, String.CASE_INSENSITIVE_ORDER))
                .map(faculty -> {
                    List<Course> assignedCourses = findCoursesByFaculty(faculty.getId());
                    int studentCount = assignedCourses.stream().mapToInt(course -> course.getStudentIds().size()).sum();
                    return new Dtos.FacultyWorkload(
                            faculty.getFullName(),
                            faculty.getDepartment(),
                            assignedCourses.size(),
                            studentCount
                    );
                })
                .toList();
    }

    List<Dtos.RiskAlert> getRiskAlerts() {
        Map<String, Student> studentMap = allStudents().stream()
                .collect(Collectors.toMap(Student::getId, student -> student));
        Map<String, List<AttendanceRecord>> attendanceByKey = groupAttendanceByKey(allAttendance());
        Map<String, List<ResultRecord>> resultsByKey = groupResultsByKey(allResults());

        List<Dtos.RiskAlert> alerts = new ArrayList<>();
        for (Course course : allCourses()) {
            for (String studentId : course.getStudentIds()) {
                Student student = studentMap.get(studentId);
                if (student == null) {
                    continue;
                }

                double attendance = attendanceRate(attendanceByKey.get(pairKey(course.getId(), studentId)));
                double results = averageScore(resultsByKey.get(pairKey(course.getId(), studentId)));
                if (attendance < 75.0 || results < 50.0) {
                    alerts.add(new Dtos.RiskAlert(
                            student.getFullName(),
                            student.getEnrollmentNo(),
                            course.getCode(),
                            attendance,
                            results
                    ));
                }
            }
        }

        return alerts.stream()
                .sorted(Comparator.comparing(Dtos.RiskAlert::attendanceRate)
                        .thenComparing(Dtos.RiskAlert::averageScore))
                .toList();
    }

    List<Dtos.FacultyCourseCard> getFacultyCourseCards(String facultyId) {
        List<AttendanceRecord> attendance = allAttendance();
        List<ResultRecord> results = allResults();

        return findCoursesByFaculty(facultyId).stream()
                .sorted(Comparator.comparing(Course::getCode, String.CASE_INSENSITIVE_ORDER))
                .map(course -> new Dtos.FacultyCourseCard(
                        course.getId(),
                        course.getCode(),
                        course.getTitle(),
                        course.getDepartment(),
                        course.getStudentIds().size(),
                        attendance.stream().filter(record -> course.getId().equals(record.getCourseId())).count(),
                        results.stream().filter(record -> course.getId().equals(record.getCourseId())).count()
                ))
                .toList();
    }

    Dtos.FacultyCourseData getFacultyCourseData(String facultyId, String courseId) {
        Course course = getFacultyCourse(courseId, facultyId);
        Map<String, Student> studentMap = allStudents().stream()
                .collect(Collectors.toMap(Student::getId, student -> student));
        Map<String, List<AttendanceRecord>> attendanceByKey = groupAttendanceByKey(findAttendanceByCourse(courseId));
        Map<String, List<ResultRecord>> resultsByKey = groupResultsByKey(findResultsByCourse(courseId));

        List<Dtos.StudentRosterEntry> roster = course.getStudentIds().stream()
                .map(studentMap::get)
                .filter(student -> student != null)
                .sorted(Comparator.comparing(Student::getFullName, String.CASE_INSENSITIVE_ORDER))
                .map(student -> new Dtos.StudentRosterEntry(
                        student.getId(),
                        student.getFullName(),
                        student.getEnrollmentNo(),
                        student.getSemester(),
                        attendanceRate(attendanceByKey.get(pairKey(courseId, student.getId()))),
                        averageScore(resultsByKey.get(pairKey(courseId, student.getId())))
                ))
                .toList();

        return new Dtos.FacultyCourseData(course, roster);
    }

    List<Dtos.AttendanceCaptureRow> getAttendanceCaptureRows(String facultyId, String courseId, LocalDate attendanceDate) {
        Course course = getFacultyCourse(courseId, facultyId);
        Map<String, Student> studentMap = allStudents().stream()
                .collect(Collectors.toMap(Student::getId, student -> student));
        Map<String, AttendanceStatus> savedStatuses = findAttendanceByCourse(courseId).stream()
                .filter(record -> attendanceDate.equals(record.getAttendanceDate()))
                .collect(Collectors.toMap(
                        AttendanceRecord::getStudentId,
                        AttendanceRecord::getStatus,
                        (left, right) -> right
                ));

        return course.getStudentIds().stream()
                .map(studentMap::get)
                .filter(student -> student != null)
                .sorted(Comparator.comparing(Student::getFullName, String.CASE_INSENSITIVE_ORDER))
                .map(student -> new Dtos.AttendanceCaptureRow(
                        student.getId(),
                        student.getFullName(),
                        student.getEnrollmentNo(),
                        savedStatuses.getOrDefault(student.getId(), AttendanceStatus.PRESENT)
                ))
                .toList();
    }

    void saveAttendance(String facultyId, String courseId, LocalDate attendanceDate, Map<String, String> statuses) {
        if (attendanceDate == null) {
            throw new IllegalArgumentException("Attendance date is required.");
        }

        Course course = getFacultyCourse(courseId, facultyId);
        for (String studentId : course.getStudentIds()) {
            AttendanceStatus status = parseAttendanceStatus(statuses.get(studentId));
            AttendanceRecord record = mongoTemplate.findOne(
                    Query.query(Criteria.where("courseId").is(courseId)
                            .and("studentId").is(studentId)
                            .and("attendanceDate").is(attendanceDate)),
                    AttendanceRecord.class
            );

            if (record == null) {
                record = new AttendanceRecord();
            }

            record.setCourseId(courseId);
            record.setStudentId(studentId);
            record.setAttendanceDate(attendanceDate);
            record.setStatus(status);
            record.setRecordedByFacultyId(facultyId);
            mongoTemplate.save(record);
        }
    }

    List<Dtos.RecentAttendanceRow> getRecentAttendanceRows(String facultyId, String courseId) {
        getFacultyCourse(courseId, facultyId);
        Map<LocalDate, List<AttendanceRecord>> grouped = findAttendanceByCourse(courseId).stream()
                .collect(Collectors.groupingBy(AttendanceRecord::getAttendanceDate));

        return grouped.entrySet().stream()
                .sorted(Map.Entry.<LocalDate, List<AttendanceRecord>>comparingByKey().reversed())
                .limit(5)
                .map(entry -> {
                    long present = entry.getValue().stream()
                            .filter(record -> record.getStatus() == AttendanceStatus.PRESENT)
                            .count();
                    return new Dtos.RecentAttendanceRow(
                            entry.getKey(),
                            present,
                            entry.getValue().size(),
                            percentage(present, entry.getValue().size())
                    );
                })
                .toList();
    }

    List<Dtos.AssessmentSummary> getAssessmentSummaries(String facultyId, String courseId) {
        getFacultyCourse(courseId, facultyId);
        Map<String, List<ResultRecord>> grouped = findResultsByCourse(courseId).stream()
                .collect(Collectors.groupingBy(ResultRecord::getAssessmentName, LinkedHashMap::new, Collectors.toList()));

        return grouped.entrySet().stream()
                .map(entry -> new Dtos.AssessmentSummary(
                        entry.getKey(),
                        entry.getValue().size(),
                        averageScore(entry.getValue())
                ))
                .sorted(Comparator.comparing(Dtos.AssessmentSummary::assessmentName))
                .toList();
    }

    void saveResults(String facultyId, String courseId, String assessmentName, double maxMarks, Map<String, String> marksByStudentId) {
        if (assessmentName == null || assessmentName.isBlank()) {
            throw new IllegalArgumentException("Assessment name is required.");
        }
        if (maxMarks <= 0) {
            throw new IllegalArgumentException("Maximum marks must be greater than zero.");
        }

        Course course = getFacultyCourse(courseId, facultyId);
        for (String studentId : course.getStudentIds()) {
            String rawMarks = marksByStudentId.get(studentId);
            if (rawMarks == null || rawMarks.isBlank()) {
                continue;
            }

            double marksObtained;
            try {
                marksObtained = Double.parseDouble(rawMarks);
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Marks must be numeric.");
            }

            ResultRecord record = mongoTemplate.findOne(
                    Query.query(Criteria.where("courseId").is(courseId)
                            .and("studentId").is(studentId)
                            .and("assessmentName").regex(exactPattern(assessmentName.trim()))),
                    ResultRecord.class
            );

            if (record == null) {
                record = new ResultRecord();
            }

            record.setCourseId(courseId);
            record.setStudentId(studentId);
            record.setAssessmentName(assessmentName.trim());
            record.setMarksObtained(marksObtained);
            record.setMaxMarks(maxMarks);
            record.setRecordedByFacultyId(facultyId);
            mongoTemplate.save(record);
        }
    }

    Dtos.StudentDashboardData getStudentDashboard(String studentId) {
        Student student = mongoTemplate.findById(studentId, Student.class);
        if (student == null) {
            throw new IllegalArgumentException("Student could not be found.");
        }

        Map<String, Faculty> facultyMap = allFaculty().stream()
                .collect(Collectors.toMap(Faculty::getId, faculty -> faculty));
        Map<String, List<AttendanceRecord>> attendanceByKey = groupAttendanceByKey(findAttendanceByStudent(studentId));
        Map<String, List<ResultRecord>> resultsByKey = groupResultsByKey(findResultsByStudent(studentId));

        List<Dtos.StudentCourseProgress> progress = findCoursesByStudent(studentId).stream()
                .sorted(Comparator.comparing(Course::getCode, String.CASE_INSENSITIVE_ORDER))
                .map(course -> new Dtos.StudentCourseProgress(
                        course.getCode(),
                        course.getTitle(),
                        facultyMap.containsKey(course.getFacultyId()) ? facultyMap.get(course.getFacultyId()).getFullName() : "Unassigned",
                        attendanceRate(attendanceByKey.get(pairKey(course.getId(), studentId))),
                        averageScore(resultsByKey.get(pairKey(course.getId(), studentId)))
                ))
                .toList();

        List<AttendanceRecord> attendanceRecords = findAttendanceByStudent(studentId);
        List<ResultRecord> resultRecords = findResultsByStudent(studentId);

        return new Dtos.StudentDashboardData(
                student,
                progress,
                attendanceRate(attendanceRecords),
                averageScore(resultRecords),
                resultRecords.size()
        );
    }

    List<Dtos.StudentAttendanceHistory> getStudentAttendanceHistory(String studentId) {
        Map<String, Course> courseMap = allCourses().stream()
                .collect(Collectors.toMap(Course::getId, course -> course));

        return findAttendanceByStudent(studentId).stream()
                .sorted(Comparator.comparing(AttendanceRecord::getAttendanceDate).reversed())
                .map(record -> {
                    Course course = courseMap.get(record.getCourseId());
                    return new Dtos.StudentAttendanceHistory(
                            course != null ? course.getCode() : "N/A",
                            course != null ? course.getTitle() : "Unknown Course",
                            record.getAttendanceDate(),
                            record.getStatus()
                    );
                })
                .toList();
    }

    List<Dtos.StudentResultHistory> getStudentResultHistory(String studentId) {
        Map<String, Course> courseMap = allCourses().stream()
                .collect(Collectors.toMap(Course::getId, course -> course));

        return findResultsByStudent(studentId).stream()
                .sorted(Comparator.comparing(ResultRecord::getAssessmentName))
                .map(record -> {
                    Course course = courseMap.get(record.getCourseId());
                    return new Dtos.StudentResultHistory(
                            course != null ? course.getCode() : "N/A",
                            course != null ? course.getTitle() : "Unknown Course",
                            record.getAssessmentName(),
                            round(record.getMarksObtained()),
                            round(record.getMaxMarks()),
                            percentage(record.getMarksObtained(), record.getMaxMarks())
                    );
                })
                .toList();
    }

    private List<Student> allStudents() {
        return mongoTemplate.findAll(Student.class);
    }

    private List<Faculty> allFaculty() {
        return mongoTemplate.findAll(Faculty.class);
    }

    private List<Course> allCourses() {
        return mongoTemplate.findAll(Course.class);
    }

    private List<AttendanceRecord> allAttendance() {
        return mongoTemplate.findAll(AttendanceRecord.class);
    }

    private List<ResultRecord> allResults() {
        return mongoTemplate.findAll(ResultRecord.class);
    }

    private long countAll(Class<?> type) {
        return mongoTemplate.count(new Query(), type);
    }

    private List<Course> findCoursesByFaculty(String facultyId) {
        return mongoTemplate.find(Query.query(Criteria.where("facultyId").is(facultyId)), Course.class);
    }

    private List<Course> findCoursesByStudent(String studentId) {
        return mongoTemplate.find(Query.query(Criteria.where("studentIds").in(studentId)), Course.class);
    }

    private List<AttendanceRecord> findAttendanceByCourse(String courseId) {
        return mongoTemplate.find(Query.query(Criteria.where("courseId").is(courseId)), AttendanceRecord.class);
    }

    private List<AttendanceRecord> findAttendanceByStudent(String studentId) {
        return mongoTemplate.find(Query.query(Criteria.where("studentId").is(studentId)), AttendanceRecord.class);
    }

    private List<ResultRecord> findResultsByCourse(String courseId) {
        return mongoTemplate.find(Query.query(Criteria.where("courseId").is(courseId)), ResultRecord.class);
    }

    private List<ResultRecord> findResultsByStudent(String studentId) {
        return mongoTemplate.find(Query.query(Criteria.where("studentId").is(studentId)), ResultRecord.class);
    }

    private boolean existsIgnoreCase(String field, String value, Class<?> type) {
        return mongoTemplate.exists(Query.query(Criteria.where(field).regex(exactPattern(value.trim()))), type);
    }

    private Pattern exactPattern(String value) {
        return Pattern.compile("^" + Pattern.quote(value) + "$", Pattern.CASE_INSENSITIVE);
    }

    private void validateUniqueStudent(String enrollmentNo, String email, String username) {
        if (existsIgnoreCase("enrollmentNo", enrollmentNo, Student.class)) {
            throw new IllegalArgumentException("Enrollment number already exists.");
        }
        if (existsIgnoreCase("email", email, Student.class)) {
            throw new IllegalArgumentException("Student email already exists.");
        }
        if (existsIgnoreCase("username", username, AppUser.class)) {
            throw new IllegalArgumentException("Username already exists.");
        }
    }

    private void validateUniqueFaculty(String employeeNo, String email, String username) {
        if (existsIgnoreCase("employeeNo", employeeNo, Faculty.class)) {
            throw new IllegalArgumentException("Employee number already exists.");
        }
        if (existsIgnoreCase("email", email, Faculty.class)) {
            throw new IllegalArgumentException("Faculty email already exists.");
        }
        if (existsIgnoreCase("username", username, AppUser.class)) {
            throw new IllegalArgumentException("Username already exists.");
        }
    }

    private Map<String, AppUser> getUsersByProfile(Role role) {
        return mongoTemplate.find(Query.query(Criteria.where("role").is(role)), AppUser.class).stream()
                .filter(user -> user.getProfileId() != null)
                .collect(Collectors.toMap(AppUser::getProfileId, user -> user, (left, right) -> left));
    }

    private Map<String, Long> buildStudentCourseCounts() {
        Map<String, Long> counts = new HashMap<>();
        for (Course course : allCourses()) {
            for (String studentId : course.getStudentIds()) {
                counts.merge(studentId, 1L, Long::sum);
            }
        }
        return counts;
    }

    private Course getCourse(String courseId) {
        Course course = mongoTemplate.findById(courseId, Course.class);
        if (course == null) {
            throw new IllegalArgumentException("Course could not be found.");
        }
        return course;
    }

    private Course getFacultyCourse(String courseId, String facultyId) {
        Course course = getCourse(courseId);
        if (!facultyId.equals(course.getFacultyId())) {
            throw new IllegalArgumentException("You are not assigned to this course.");
        }
        return course;
    }

    private Map<String, List<AttendanceRecord>> groupAttendanceByKey(List<AttendanceRecord> records) {
        return records.stream()
                .collect(Collectors.groupingBy(record -> pairKey(record.getCourseId(), record.getStudentId())));
    }

    private Map<String, List<ResultRecord>> groupResultsByKey(List<ResultRecord> records) {
        return records.stream()
                .collect(Collectors.groupingBy(record -> pairKey(record.getCourseId(), record.getStudentId())));
    }

    private String pairKey(String courseId, String studentId) {
        return courseId + "::" + studentId;
    }

    private AttendanceStatus parseAttendanceStatus(String value) {
        if (value == null || value.isBlank()) {
            return AttendanceStatus.PRESENT;
        }
        return switch (value.trim().toUpperCase(Locale.ROOT)) {
            case "ABSENT" -> AttendanceStatus.ABSENT;
            case "LATE" -> AttendanceStatus.LATE;
            default -> AttendanceStatus.PRESENT;
        };
    }

    private double attendanceRate(List<AttendanceRecord> records) {
        if (records == null || records.isEmpty()) {
            return 0.0;
        }
        long presentCount = records.stream().filter(record -> record.getStatus() == AttendanceStatus.PRESENT).count();
        return percentage(presentCount, records.size());
    }

    private double averageScore(List<ResultRecord> records) {
        if (records == null || records.isEmpty()) {
            return 0.0;
        }
        return round(records.stream()
                .mapToDouble(record -> percentage(record.getMarksObtained(), record.getMaxMarks()))
                .average()
                .orElse(0.0));
    }

    private double percentage(double value, double total) {
        if (total <= 0) {
            return 0.0;
        }
        return round((value * 100.0) / total);
    }

    private double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
