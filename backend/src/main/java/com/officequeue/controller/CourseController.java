package com.officequeue.controller;

import com.officequeue.dto.CreateCourseRequest;
import com.officequeue.dto.CustomFieldsUpdateRequest;
import com.officequeue.dto.DashboardResponse;
import com.officequeue.dto.JoinCourseRequest;
import com.officequeue.dto.StaffUpdateRequest;
import com.officequeue.model.Course;
import com.officequeue.model.Question;
import com.officequeue.model.User;
import com.officequeue.security.SecurityUtils;
import com.officequeue.service.CourseService;
import com.officequeue.service.DashboardService;
import com.officequeue.service.EnrollmentService;
import com.officequeue.service.QuestionService;
import com.officequeue.dto.AskQuestionRequest;
import com.officequeue.dto.QueueItemResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/courses")
public class CourseController {

    private final CourseService courseService;
    private final QuestionService questionService;
    private final DashboardService dashboardService;
    private final EnrollmentService enrollmentService;

    public CourseController(
            CourseService courseService,
            QuestionService questionService,
            DashboardService dashboardService,
            EnrollmentService enrollmentService) {
        this.courseService = courseService;
        this.questionService = questionService;
        this.dashboardService = dashboardService;
        this.enrollmentService = enrollmentService;
    }

    @GetMapping
    public List<Course> listCourses() {
        return courseService.listEnrolledCourses(SecurityUtils.currentUser());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Course createCourse(@Valid @RequestBody CreateCourseRequest request) {
        return courseService.createCourse(SecurityUtils.currentUser(), request);
    }

    @PostMapping("/join")
    public Course joinCourse(@Valid @RequestBody JoinCourseRequest request) {
        return courseService.joinByCode(SecurityUtils.currentUser(), request.getCode());
    }

    @GetMapping("/{id}")
    public Course getCourse(@PathVariable String id) {
        User user = enrollmentService.reload(SecurityUtils.currentUser());
        enrollmentService.requireEnrollment(user, id);
        return courseService.getCourse(id);
    }

    @PatchMapping("/{id}/staff")
    public Course updateStaff(@PathVariable String id, @Valid @RequestBody StaffUpdateRequest request) {
        return courseService.updateStaff(SecurityUtils.currentUser(), id, request);
    }

    @PatchMapping("/{id}/custom-fields")
    public Course updateCustomFields(@PathVariable String id, @Valid @RequestBody CustomFieldsUpdateRequest request) {
        return courseService.updateCustomFields(SecurityUtils.currentUser(), id, request);
    }

    @PostMapping("/{id}/questions")
    @ResponseStatus(HttpStatus.CREATED)
    public Question askQuestion(@PathVariable String id, @Valid @RequestBody AskQuestionRequest request) {
        return questionService.askQuestion(SecurityUtils.currentUser(), id, request);
    }

    @GetMapping("/{id}/queue")
    public Page<QueueItemResponse> getQueue(
            @PathVariable String id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return questionService.getQueue(SecurityUtils.currentUser(), id, page, size);
    }

    @GetMapping("/{id}/faq")
    public List<Question> getFaq(
            @PathVariable String id,
            @RequestParam(required = false) String topic,
            @RequestParam(required = false) String q) {
        return questionService.searchFaq(SecurityUtils.currentUser(), id, topic, q);
    }

    @GetMapping("/{id}/dashboard")
    public DashboardResponse getDashboard(@PathVariable String id) {
        return dashboardService.getDashboard(SecurityUtils.currentUser(), id);
    }
}
