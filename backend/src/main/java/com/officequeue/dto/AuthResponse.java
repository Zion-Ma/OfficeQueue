package com.officequeue.dto;

import com.officequeue.model.Enrollment;

import java.util.List;

public class AuthResponse {
    private String token;
    private String userId;
    private String email;
    private String displayName;
    private List<Enrollment> enrollments;

    public AuthResponse() {
    }

    public AuthResponse(String token, String userId, String email, String displayName, List<Enrollment> enrollments) {
        this.token = token;
        this.userId = userId;
        this.email = email;
        this.displayName = displayName;
        this.enrollments = enrollments;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public List<Enrollment> getEnrollments() {
        return enrollments;
    }

    public void setEnrollments(List<Enrollment> enrollments) {
        this.enrollments = enrollments;
    }
}
