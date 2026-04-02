package com.college.management;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

@Configuration
class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/css/**", "/login").permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers("/faculty/**").hasRole("FACULTY")
                        .requestMatchers("/student/**").hasRole("STUDENT")
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/", true)
                        .failureUrl("/login?error")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutSuccessUrl("/login?logout")
                        .permitAll()
                )
                .httpBasic(Customizer.withDefaults());

        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}

@Service
class CustomUserDetailsService implements UserDetailsService {

    private final MongoTemplate mongoTemplate;

    CustomUserDetailsService(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        AppUser user = mongoTemplate.findOne(
                Query.query(Criteria.where("username").is(username)),
                AppUser.class
        );

        if (user == null) {
            throw new UsernameNotFoundException("User not found");
        }

        return User.withUsername(user.getUsername())
                .password(user.getPassword())
                .roles(user.getRole().name())
                .build();
    }
}

@Component
class DemoDataInitializer implements CommandLineRunner {

    private final MongoTemplate mongoTemplate;
    private final PasswordEncoder passwordEncoder;

    DemoDataInitializer(MongoTemplate mongoTemplate, PasswordEncoder passwordEncoder) {
        this.mongoTemplate = mongoTemplate;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (mongoTemplate.count(new Query(), AppUser.class) > 0) {
            return;
        }

        Faculty alice = new Faculty();
        alice.setEmployeeNo("FAC101");
        alice.setFullName("Dr. Alice Sharma");
        alice.setEmail("alice.sharma@college.edu");
        alice.setDepartment("Computer Science");
        mongoTemplate.save(alice);

        Faculty raj = new Faculty();
        raj.setEmployeeNo("FAC102");
        raj.setFullName("Prof. Raj Verma");
        raj.setEmail("raj.verma@college.edu");
        raj.setDepartment("Engineering");
        mongoTemplate.save(raj);

        Student priya = new Student();
        priya.setEnrollmentNo("CS2301");
        priya.setFullName("Priya Nair");
        priya.setEmail("priya.nair@student.edu");
        priya.setDepartment("Computer Science");
        priya.setSemester(5);
        mongoTemplate.save(priya);

        Student arjun = new Student();
        arjun.setEnrollmentNo("CS2302");
        arjun.setFullName("Arjun Patel");
        arjun.setEmail("arjun.patel@student.edu");
        arjun.setDepartment("Computer Science");
        arjun.setSemester(5);
        mongoTemplate.save(arjun);

        Student neha = new Student();
        neha.setEnrollmentNo("EN2304");
        neha.setFullName("Neha Singh");
        neha.setEmail("neha.singh@student.edu");
        neha.setDepartment("Engineering");
        neha.setSemester(3);
        mongoTemplate.save(neha);

        Course dataStructures = new Course();
        dataStructures.setCode("CS301");
        dataStructures.setTitle("Data Structures");
        dataStructures.setDepartment("Computer Science");
        dataStructures.setCredits(4);
        dataStructures.setFacultyId(alice.getId());
        dataStructures.setStudentIds(new ArrayList<>(List.of(priya.getId(), arjun.getId())));
        mongoTemplate.save(dataStructures);

        Course databases = new Course();
        databases.setCode("CS305");
        databases.setTitle("Database Management");
        databases.setDepartment("Computer Science");
        databases.setCredits(4);
        databases.setFacultyId(alice.getId());
        databases.setStudentIds(new ArrayList<>(List.of(priya.getId(), neha.getId())));
        mongoTemplate.save(databases);

        Course engineeringMath = new Course();
        engineeringMath.setCode("EN210");
        engineeringMath.setTitle("Applied Mathematics");
        engineeringMath.setDepartment("Engineering");
        engineeringMath.setCredits(3);
        engineeringMath.setFacultyId(raj.getId());
        engineeringMath.setStudentIds(new ArrayList<>(List.of(arjun.getId(), neha.getId())));
        mongoTemplate.save(engineeringMath);

        mongoTemplate.save(createUser("admin", "admin123", Role.ADMIN, null, "System Admin"));
        mongoTemplate.save(createUser("faculty.alice", "faculty123", Role.FACULTY, alice.getId(), alice.getFullName()));
        mongoTemplate.save(createUser("faculty.raj", "faculty123", Role.FACULTY, raj.getId(), raj.getFullName()));
        mongoTemplate.save(createUser("student.priya", "student123", Role.STUDENT, priya.getId(), priya.getFullName()));
        mongoTemplate.save(createUser("student.arjun", "student123", Role.STUDENT, arjun.getId(), arjun.getFullName()));
        mongoTemplate.save(createUser("student.neha", "student123", Role.STUDENT, neha.getId(), neha.getFullName()));

        mongoTemplate.save(buildAttendance(dataStructures, priya, alice, LocalDate.now().minusDays(3), AttendanceStatus.PRESENT));
        mongoTemplate.save(buildAttendance(dataStructures, arjun, alice, LocalDate.now().minusDays(3), AttendanceStatus.ABSENT));
        mongoTemplate.save(buildAttendance(dataStructures, priya, alice, LocalDate.now().minusDays(1), AttendanceStatus.PRESENT));
        mongoTemplate.save(buildAttendance(dataStructures, arjun, alice, LocalDate.now().minusDays(1), AttendanceStatus.LATE));
        mongoTemplate.save(buildAttendance(databases, priya, alice, LocalDate.now().minusDays(2), AttendanceStatus.PRESENT));
        mongoTemplate.save(buildAttendance(databases, neha, alice, LocalDate.now().minusDays(2), AttendanceStatus.PRESENT));
        mongoTemplate.save(buildAttendance(engineeringMath, arjun, raj, LocalDate.now().minusDays(2), AttendanceStatus.PRESENT));
        mongoTemplate.save(buildAttendance(engineeringMath, neha, raj, LocalDate.now().minusDays(2), AttendanceStatus.ABSENT));

        mongoTemplate.save(buildResult(dataStructures, priya, alice, "Quiz 1", 17, 20));
        mongoTemplate.save(buildResult(dataStructures, arjun, alice, "Quiz 1", 13, 20));
        mongoTemplate.save(buildResult(databases, priya, alice, "Midterm", 39, 50));
        mongoTemplate.save(buildResult(databases, neha, alice, "Midterm", 43, 50));
        mongoTemplate.save(buildResult(engineeringMath, arjun, raj, "Assignment 1", 16, 20));
        mongoTemplate.save(buildResult(engineeringMath, neha, raj, "Assignment 1", 11, 20));
    }

    private AppUser createUser(String username, String rawPassword, Role role, String profileId, String displayName) {
        AppUser user = new AppUser();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        user.setProfileId(profileId);
        user.setDisplayName(displayName);
        return user;
    }

    private AttendanceRecord buildAttendance(
            Course course,
            Student student,
            Faculty faculty,
            LocalDate date,
            AttendanceStatus status
    ) {
        AttendanceRecord record = new AttendanceRecord();
        record.setCourseId(course.getId());
        record.setStudentId(student.getId());
        record.setAttendanceDate(date);
        record.setStatus(status);
        record.setRecordedByFacultyId(faculty.getId());
        return record;
    }

    private ResultRecord buildResult(Course course, Student student, Faculty faculty, String assessmentName, double marks, double maxMarks) {
        ResultRecord record = new ResultRecord();
        record.setCourseId(course.getId());
        record.setStudentId(student.getId());
        record.setAssessmentName(assessmentName);
        record.setMarksObtained(marks);
        record.setMaxMarks(maxMarks);
        record.setRecordedByFacultyId(faculty.getId());
        return record;
    }
}
