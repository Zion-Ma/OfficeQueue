package com.officequeue.model;

import java.util.ArrayList;
import java.util.List;

public class CustomFieldDefinition {
    private String name;
    private String label;
    private CustomFieldType type;
    private List<String> options = new ArrayList<>();
    private boolean required;

    public CustomFieldDefinition() {
    }

    public CustomFieldDefinition(String name, String label, CustomFieldType type, List<String> options, boolean required) {
        this.name = name;
        this.label = label;
        this.type = type;
        this.options = options != null ? options : new ArrayList<>();
        this.required = required;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public CustomFieldType getType() {
        return type;
    }

    public void setType(CustomFieldType type) {
        this.type = type;
    }

    public List<String> getOptions() {
        return options;
    }

    public void setOptions(List<String> options) {
        this.options = options;
    }

    public boolean isRequired() {
        return required;
    }

    public void setRequired(boolean required) {
        this.required = required;
    }
}
