package com.college.management;

import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
class AuthController {

    @GetMapping("/login")
    String loginPage() {
        return "login";
    }

    @GetMapping("/logout")
    String logoutPage(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        if (authentication != null) {
            new SecurityContextLogoutHandler().logout(request, response, authentication);
        }
        return "redirect:/login?logout";
    }
}

@Controller
class HomeController {

    @GetMapping("/")
    String home(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return "redirect:/login";
        }

        Collection<? extends GrantedAuthority> authorities = authentication.getAuthorities();
        if (authorities.stream().anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()))) {
            return "redirect:/admin/dashboard";
        }
        if (authorities.stream().anyMatch(authority -> "ROLE_FACULTY".equals(authority.getAuthority()))) {
            return "redirect:/faculty/dashboard";
        }
        return "redirect:/student/dashboard";
    }
}

@Controller
@RequestMapping("/admin")
class AdminController {

    private final CollegeManagementService service;

    AdminController(CollegeManagementService service) {
        this.service = service;
    }

    @GetMapping("/dashboard")
    String dashboard(Model model) {
        model.addAttribute("dashboard", service.getAdminDashboard());
        return "admin/dashboard";
    }

    @GetMapping("/students")
    String students(Model model) {
        populateStudentPage(model, new Dtos.StudentForm());
        return "admin/students";
    }

    @PostMapping("/students")
    String createStudent(
            @Valid @ModelAttribute("studentForm") Dtos.StudentForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            populateStudentPage(model, form);
            return "admin/students";
        }

        try {
            service.createStudent(form);
            redirectAttributes.addFlashAttribute("successMessage", "Student account created successfully.");
            return "redirect:/admin/students";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            populateStudentPage(model, form);
            return "admin/students";
        }
    }

    @GetMapping("/faculty")
    String faculty(Model model) {
        populateFacultyPage(model, new Dtos.FacultyForm());
        return "admin/faculty";
    }

    @PostMapping("/faculty")
    String createFaculty(
            @Valid @ModelAttribute("facultyForm") Dtos.FacultyForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            populateFacultyPage(model, form);
            return "admin/faculty";
        }

        try {
            service.createFaculty(form);
            redirectAttributes.addFlashAttribute("successMessage", "Faculty account created successfully.");
            return "redirect:/admin/faculty";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            populateFacultyPage(model, form);
            return "admin/faculty";
        }
    }

    @GetMapping("/courses")
    String courses(Model model) {
        populateCoursePage(model, new Dtos.CourseForm());
        return "admin/courses";
    }

    @PostMapping("/courses")
    String createCourse(
            @Valid @ModelAttribute("courseForm") Dtos.CourseForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            populateCoursePage(model, form);
            return "admin/courses";
        }

        try {
            service.createCourse(form);
            redirectAttributes.addFlashAttribute("successMessage", "Course created and assigned successfully.");
            return "redirect:/admin/courses";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            populateCoursePage(model, form);
            return "admin/courses";
        }
    }

    @GetMapping("/courses/{courseId}/enrollments")
    String manageEnrollments(@PathVariable String courseId, Model model) {
        model.addAttribute("courseData", service.getCourseEnrollmentData(courseId));
        return "admin/course-enrollments";
    }

    @PostMapping("/courses/{courseId}/enrollments")
    String enrollStudent(@PathVariable String courseId, @RequestParam String studentId, RedirectAttributes redirectAttributes) {
        try {
            service.enrollStudent(courseId, studentId);
            redirectAttributes.addFlashAttribute("successMessage", "Student added to the course roster.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/courses/" + courseId + "/enrollments";
    }

    @GetMapping("/attendance")
    String attendance(Model model) {
        model.addAttribute("attendanceRows", service.getAttendanceSummaries());
        return "admin/attendance";
    }

    @GetMapping("/results")
    String results(Model model) {
        model.addAttribute("resultRows", service.getResultSummaries());
        return "admin/results";
    }

    @GetMapping("/reports")
    String reports(Model model) {
        model.addAttribute("departmentSnapshots", service.getDepartmentSnapshots());
        model.addAttribute("facultyWorkloads", service.getFacultyWorkloads());
        model.addAttribute("riskAlerts", service.getRiskAlerts());
        return "admin/reports";
    }

    private void populateStudentPage(Model model, Dtos.StudentForm form) {
        if (!model.containsAttribute("studentForm")) {
            model.addAttribute("studentForm", form);
        }
        model.addAttribute("students", service.getStudentSummaries());
    }

    private void populateFacultyPage(Model model, Dtos.FacultyForm form) {
        if (!model.containsAttribute("facultyForm")) {
            model.addAttribute("facultyForm", form);
        }
        model.addAttribute("facultyMembers", service.getFacultySummaries());
    }

    private void populateCoursePage(Model model, Dtos.CourseForm form) {
        if (!model.containsAttribute("courseForm")) {
            model.addAttribute("courseForm", form);
        }
        model.addAttribute("courses", service.getCourseSummaries());
        model.addAttribute("facultyMembers", service.getFacultySummaries());
    }
}

@Controller
@RequestMapping("/faculty")
class FacultyController {

    private final CollegeManagementService service;

    FacultyController(CollegeManagementService service) {
        this.service = service;
    }

    @GetMapping("/dashboard")
    String dashboard(Authentication authentication, Model model) {
        String facultyId = currentFacultyId(authentication);
        model.addAttribute("courses", service.getFacultyCourseCards(facultyId));
        return "faculty/dashboard";
    }

    @GetMapping("/courses/{courseId}")
    String courseDetail(@PathVariable String courseId, Authentication authentication, Model model) {
        String facultyId = currentFacultyId(authentication);
        model.addAttribute("courseData", service.getFacultyCourseData(facultyId, courseId));
        return "faculty/course-detail";
    }

    @GetMapping("/courses/{courseId}/attendance")
    String attendance(
            @PathVariable String courseId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            Authentication authentication,
            Model model
    ) {
        String facultyId = currentFacultyId(authentication);
        LocalDate selectedDate = date != null ? date : LocalDate.now();
        model.addAttribute("selectedDate", selectedDate);
        model.addAttribute("courseData", service.getFacultyCourseData(facultyId, courseId));
        model.addAttribute("attendanceRows", service.getAttendanceCaptureRows(facultyId, courseId, selectedDate));
        model.addAttribute("recentAttendance", service.getRecentAttendanceRows(facultyId, courseId));
        return "faculty/attendance";
    }

    @PostMapping("/courses/{courseId}/attendance")
    String saveAttendance(
            @PathVariable String courseId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate attendanceDate,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        String facultyId = currentFacultyId(authentication);
        try {
            service.saveAttendance(facultyId, courseId, attendanceDate, extractPrefixedValues(request, "status_"));
            redirectAttributes.addFlashAttribute("successMessage", "Attendance saved successfully.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/faculty/courses/" + courseId + "/attendance?date=" + attendanceDate;
    }

    @GetMapping("/courses/{courseId}/results")
    String results(@PathVariable String courseId, Authentication authentication, Model model) {
        String facultyId = currentFacultyId(authentication);
        model.addAttribute("courseData", service.getFacultyCourseData(facultyId, courseId));
        model.addAttribute("assessmentSummaries", service.getAssessmentSummaries(facultyId, courseId));
        return "faculty/results";
    }

    @PostMapping("/courses/{courseId}/results")
    String saveResults(
            @PathVariable String courseId,
            @RequestParam String assessmentName,
            @RequestParam double maxMarks,
            Authentication authentication,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes
    ) {
        String facultyId = currentFacultyId(authentication);
        try {
            service.saveResults(facultyId, courseId, assessmentName, maxMarks, extractPrefixedValues(request, "marks_"));
            redirectAttributes.addFlashAttribute("successMessage", "Assessment marks saved successfully.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/faculty/courses/" + courseId + "/results";
    }

    private String currentFacultyId(Authentication authentication) {
        return service.getUserByUsername(authentication.getName()).getProfileId();
    }

    private Map<String, String> extractPrefixedValues(HttpServletRequest request, String prefix) {
        Map<String, String> values = new HashMap<>();
        request.getParameterMap().forEach((key, rawValues) -> {
            if (key.startsWith(prefix) && rawValues.length > 0) {
                values.put(key.substring(prefix.length()), rawValues[0]);
            }
        });
        return values;
    }
}

@Controller
@RequestMapping("/student")
class StudentController {

    private final CollegeManagementService service;

    StudentController(CollegeManagementService service) {
        this.service = service;
    }

    @GetMapping("/dashboard")
    String dashboard(Authentication authentication, Model model) {
        String studentId = currentStudentId(authentication);
        model.addAttribute("dashboard", service.getStudentDashboard(studentId));
        return "student/dashboard";
    }

    @GetMapping("/attendance")
    String attendance(Authentication authentication, Model model) {
        String studentId = currentStudentId(authentication);
        model.addAttribute("attendanceHistory", service.getStudentAttendanceHistory(studentId));
        return "student/attendance";
    }

    @GetMapping("/results")
    String results(Authentication authentication, Model model) {
        String studentId = currentStudentId(authentication);
        model.addAttribute("resultHistory", service.getStudentResultHistory(studentId));
        return "student/results";
    }

    private String currentStudentId(Authentication authentication) {
        return service.getUserByUsername(authentication.getName()).getProfileId();
    }
}
