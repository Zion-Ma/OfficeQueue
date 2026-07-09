package com.officequeue.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.HashMap;
import java.util.Map;

public class AskQuestionRequest {
    @NotBlank
    @Size(max = 200)
    private String title;

    @NotBlank
    @Size(max = 5000)
    private String body;

    @NotBlank
    private String topic;

    private Map<String, Object> customFieldValues = new HashMap<>();

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        this.topic = topic;
    }

    public Map<String, Object> getCustomFieldValues() {
        return customFieldValues;
    }

    public void setCustomFieldValues(Map<String, Object> customFieldValues) {
        this.customFieldValues = customFieldValues;
    }
}
