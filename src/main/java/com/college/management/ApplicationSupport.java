package com.college.management;

import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.authentication.DisabledException;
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
                .csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/css/**", "/login", "/register", "/verify-otp", "/resend-otp", "/api/auth/**").permitAll()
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
class EmailService {

    private final JavaMailSender mailSender;

    @org.springframework.beans.factory.annotation.Value("${spring.mail.username:noreply@college.edu}")
    private String mailFrom;

    EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendOtp(String toEmail, String otp) {
        System.out.println("[REGISTER/LOGIN OTP] Code for " + toEmail + ": " + otp);
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            if (mailFrom != null && !mailFrom.isBlank() && !mailFrom.contains("your-email")) {
                message.setFrom(mailFrom);
            }
            message.setTo(toEmail);
            message.setSubject("OTP Verification Code");
            message.setText("Your OTP code is " + otp);
            mailSender.send(message);
            System.out.println("[OTP SERVICE] Email sent successfully to " + toEmail);
        } catch (Exception e) {
            System.err.println("[OTP SERVICE] Could not send email via SMTP: " + e.getMessage());
        }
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
        String cleanUsername = username.toLowerCase().trim();
        AppUser user = mongoTemplate.findOne(
                Query.query(new Criteria().orOperator(
                        Criteria.where("username").is(cleanUsername),
                        Criteria.where("email").is(cleanUsername)
                )),
                AppUser.class
        );

        if (user == null) {
            throw new UsernameNotFoundException("User not found: " + username);
        }

        if (!user.isVerified()) {
            throw new DisabledException("Account is not verified. Please verify your OTP code.");
        }

        return User.withUsername(user.getUsername())
                .password(user.getPassword())
                .roles(user.getRole().name())
                .build();
    }
}

@Component
class DemoDataCleaner implements CommandLineRunner {

    private final MongoTemplate mongoTemplate;

    DemoDataCleaner(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Override
    public void run(String... args) {
        // Remove hardcoded demo fake users from database
        List<String> fakeUsernames = List.of(
                "admin", "faculty.alice", "faculty.raj",
                "student.priya", "student.arjun", "student.neha"
        );
        for (String fakeUsername : fakeUsernames) {
            mongoTemplate.remove(Query.query(Criteria.where("username").is(fakeUsername)), AppUser.class);
        }

        // Remove hardcoded fake demo faculty members
        mongoTemplate.remove(Query.query(Criteria.where("employeeNo").in("FAC101", "FAC102")), Faculty.class);
        mongoTemplate.remove(Query.query(Criteria.where("email").in("alice.sharma@college.edu", "raj.verma@college.edu")), Faculty.class);

        // Remove hardcoded fake demo students
        mongoTemplate.remove(Query.query(Criteria.where("enrollmentNo").in("CS2301", "CS2302", "EN2304")), Student.class);
        mongoTemplate.remove(Query.query(Criteria.where("email").in("priya.nair@student.edu", "arjun.patel@student.edu", "neha.singh@student.edu")), Student.class);

        // Remove hardcoded fake demo courses
        mongoTemplate.remove(Query.query(Criteria.where("code").in("CS301", "CS305", "EN210")), Course.class);

        System.out.println("[DATA CLEANER] Completely purged all fake demo faculty, students, courses, and accounts from MongoDB Atlas.");
    }
}


