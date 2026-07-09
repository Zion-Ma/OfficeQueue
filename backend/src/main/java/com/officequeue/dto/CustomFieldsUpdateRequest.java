package com.officequeue.dto;

import com.officequeue.model.CustomFieldDefinition;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public class CustomFieldsUpdateRequest {
    @NotNull
    @Valid
    private List<CustomFieldDefinition> customFields;

    public List<CustomFieldDefinition> getCustomFields() {
        return customFields;
    }

    public void setCustomFields(List<CustomFieldDefinition> customFields) {
        this.customFields = customFields;
    }
}
