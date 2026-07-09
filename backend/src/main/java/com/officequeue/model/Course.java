package com.officequeue.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.List;

@Document(collection = "courses")
public class Course {
    @Id
    private String id;
    private String code;
    private String name;
    private String term;
    private List<String> topics = new ArrayList<>();
    private List<CustomFieldDefinition> customFields = new ArrayList<>();

    public Course() {
    }

    public Course(String code, String name, String term, List<String> topics) {
        this.code = code;
        this.name = name;
        this.term = term;
        this.topics = topics != null ? topics : new ArrayList<>();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getTerm() {
        return term;
    }

    public void setTerm(String term) {
        this.term = term;
    }

    public List<String> getTopics() {
        return topics;
    }

    public void setTopics(List<String> topics) {
        this.topics = topics;
    }

    public List<CustomFieldDefinition> getCustomFields() {
        return customFields;
    }

    public void setCustomFields(List<CustomFieldDefinition> customFields) {
        this.customFields = customFields;
    }
}
