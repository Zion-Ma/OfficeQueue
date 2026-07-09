package com.officequeue.service;

import com.officequeue.exception.ForbiddenException;
import com.officequeue.exception.NotFoundException;
import com.officequeue.model.Enrollment;
import com.officequeue.model.Role;
import com.officequeue.model.User;
import com.officequeue.repository.UserRepository;
import org.springframework.stereotype.Service;

@Service
public class EnrollmentService {

    private final UserRepository userRepository;

    public EnrollmentService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Role requireEnrollment(User user, String courseId) {
        return findRole(user, courseId)
                .orElseThrow(() -> new ForbiddenException("You are not enrolled in this course"));
    }

    public Role requireRoleAtLeast(User user, String courseId, Role minimum) {
        Role role = requireEnrollment(user, courseId);
        if (roleOrdinal(role) < roleOrdinal(minimum)) {
            throw new ForbiddenException("Insufficient role for this action");
        }
        return role;
    }

    public java.util.Optional<Role> findRole(User user, String courseId) {
        return user.getEnrollments().stream()
                .filter(e -> courseId.equals(e.getCourseId()))
                .map(Enrollment::getRole)
                .findFirst();
    }

    public User reload(User user) {
        return userRepository.findById(user.getId())
                .orElseThrow(() -> new NotFoundException("User not found"));
    }

    private int roleOrdinal(Role role) {
        return switch (role) {
            case STUDENT -> 1;
            case TA -> 2;
            case INSTRUCTOR -> 3;
        };
    }
}
