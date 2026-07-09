package com.officequeue.dto;

import com.officequeue.model.Question;
import com.officequeue.model.QuestionStatus;

import java.time.Instant;
import java.util.Map;

public class QueueItemResponse {
    private String id;
    private String courseId;
    private String studentId;
    private String title;
    private String body;
    private String topic;
    private Map<String, Object> customFieldValues;
    private QuestionStatus status;
    private String claimedBy;
    private String answer;
    private Instant createdAt;
    private Instant claimedAt;
    private Instant resolvedAt;
    private long position;

    public static QueueItemResponse from(Question question, long position) {
        QueueItemResponse response = new QueueItemResponse();
        response.id = question.getId();
        response.courseId = question.getCourseId();
        response.studentId = question.getStudentId();
        response.title = question.getTitle();
        response.body = question.getBody();
        response.topic = question.getTopic();
        response.customFieldValues = question.getCustomFieldValues();
        response.status = question.getStatus();
        response.claimedBy = question.getClaimedBy();
        response.answer = question.getAnswer();
        response.createdAt = question.getCreatedAt();
        response.claimedAt = question.getClaimedAt();
        response.resolvedAt = question.getResolvedAt();
        response.position = position;
        return response;
    }

    public String getId() {
        return id;
    }

    public String getCourseId() {
        return courseId;
    }

    public String getStudentId() {
        return studentId;
    }

    public String getTitle() {
        return title;
    }

    public String getBody() {
        return body;
    }

    public String getTopic() {
        return topic;
    }

    public Map<String, Object> getCustomFieldValues() {
        return customFieldValues;
    }

    public QuestionStatus getStatus() {
        return status;
    }

    public String getClaimedBy() {
        return claimedBy;
    }

    public String getAnswer() {
        return answer;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getClaimedAt() {
        return claimedAt;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public long getPosition() {
        return position;
    }
}
