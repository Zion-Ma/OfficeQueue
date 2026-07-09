package com.officequeue.model;

public class Enrollment {
    private String courseId;
    private Role role;

    public Enrollment() {
    }

    public Enrollment(String courseId, Role role) {
        this.courseId = courseId;
        this.role = role;
    }

    public String getCourseId() {
        return courseId;
    }

    public void setCourseId(String courseId) {
        this.courseId = courseId;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }
}
