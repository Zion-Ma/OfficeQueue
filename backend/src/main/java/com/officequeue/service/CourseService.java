package com.officequeue.service;

import com.officequeue.dto.CreateCourseRequest;
import com.officequeue.dto.CustomFieldsUpdateRequest;
import com.officequeue.dto.StaffUpdateRequest;
import com.officequeue.exception.BadRequestException;
import com.officequeue.exception.ConflictException;
import com.officequeue.exception.NotFoundException;
import com.officequeue.model.Course;
import com.officequeue.model.Enrollment;
import com.officequeue.model.Role;
import com.officequeue.model.User;
import com.officequeue.repository.CourseRepository;
import com.officequeue.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class CourseService {

    private final CourseRepository courseRepository;
    private final UserRepository userRepository;
    private final EnrollmentService enrollmentService;
    private final CustomFieldValidationService customFieldValidationService;

    public CourseService(
            CourseRepository courseRepository,
            UserRepository userRepository,
            EnrollmentService enrollmentService,
            CustomFieldValidationService customFieldValidationService) {
        this.courseRepository = courseRepository;
        this.userRepository = userRepository;
        this.enrollmentService = enrollmentService;
        this.customFieldValidationService = customFieldValidationService;
    }

    public Course createCourse(User creator, CreateCourseRequest request) {
        String code = request.getCode().trim();
        if (courseRepository.findByCodeIgnoreCase(code).isPresent()) {
            throw new ConflictException("Course code already exists");
        }
        Course course = new Course(
                code,
                request.getName().trim(),
                request.getTerm().trim(),
                request.getTopics().stream().map(String::trim).filter(s -> !s.isEmpty()).toList());
        course = courseRepository.save(course);

        User user = enrollmentService.reload(creator);
        user.getEnrollments().add(new Enrollment(course.getId(), Role.INSTRUCTOR));
        userRepository.save(user);
        return course;
    }

    public List<Course> listEnrolledCourses(User user) {
        User fresh = enrollmentService.reload(user);
        List<String> ids = fresh.getEnrollments().stream()
                .map(Enrollment::getCourseId)
                .collect(Collectors.toList());
        if (ids.isEmpty()) {
            return List.of();
        }
        return courseRepository.findByIdIn(ids);
    }

    public Course getCourse(String courseId) {
        return courseRepository.findById(courseId)
                .orElseThrow(() -> new NotFoundException("Course not found"));
    }

    public Course joinByCode(User user, String code) {
        Course course = courseRepository.findByCodeIgnoreCase(code.trim())
                .orElseThrow(() -> new NotFoundException("Course not found"));
        User fresh = enrollmentService.reload(user);
        if (enrollmentService.findRole(fresh, course.getId()).isPresent()) {
            return course;
        }
        fresh.getEnrollments().add(new Enrollment(course.getId(), Role.STUDENT));
        userRepository.save(fresh);
        return course;
    }

    public Course updateStaff(User actor, String courseId, StaffUpdateRequest request) {
        enrollmentService.requireRoleAtLeast(enrollmentService.reload(actor), courseId, Role.INSTRUCTOR);
        Course course = getCourse(courseId);
        User target = userRepository.findByEmail(request.getEmail().trim().toLowerCase())
                .orElseThrow(() -> new NotFoundException("User with that email not found"));

        if (request.getAction() == StaffUpdateRequest.Action.ADD) {
            enrollmentService.findRole(target, courseId).ifPresent(role -> {
                if (role == Role.INSTRUCTOR) {
                    throw new BadRequestException("Cannot change an instructor via staff endpoint");
                }
            });
            target.getEnrollments().removeIf(e -> courseId.equals(e.getCourseId()));
            target.getEnrollments().add(new Enrollment(courseId, Role.TA));
            userRepository.save(target);
        } else {
            Role existing = enrollmentService.findRole(target, courseId)
                    .orElseThrow(() -> new BadRequestException("User is not enrolled in this course"));
            if (existing == Role.INSTRUCTOR) {
                throw new BadRequestException("Cannot remove an instructor via staff endpoint");
            }
            if (existing != Role.TA) {
                throw new BadRequestException("User is not a TA in this course");
            }
            target.getEnrollments().removeIf(e -> courseId.equals(e.getCourseId()));
            target.getEnrollments().add(new Enrollment(courseId, Role.STUDENT));
            userRepository.save(target);
        }
        return course;
    }

    public Course updateCustomFields(User actor, String courseId, CustomFieldsUpdateRequest request) {
        enrollmentService.requireRoleAtLeast(enrollmentService.reload(actor), courseId, Role.INSTRUCTOR);
        customFieldValidationService.validateDefinitions(request.getCustomFields());
        Course course = getCourse(courseId);
        course.setCustomFields(new ArrayList<>(request.getCustomFields()));
        return courseRepository.save(course);
    }
}
