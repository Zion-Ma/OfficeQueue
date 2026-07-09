package com.officequeue.service;

import com.officequeue.exception.BadRequestException;
import com.officequeue.model.CustomFieldDefinition;
import com.officequeue.model.CustomFieldType;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class CustomFieldValidationService {

    public void validateDefinitions(List<CustomFieldDefinition> fields) {
        if (fields == null) {
            throw new BadRequestException("customFields is required");
        }
        Set<String> names = new HashSet<>();
        for (CustomFieldDefinition field : fields) {
            if (field.getName() == null || field.getName().isBlank()) {
                throw new BadRequestException("Custom field name is required");
            }
            if (field.getLabel() == null || field.getLabel().isBlank()) {
                throw new BadRequestException("Custom field label is required for " + field.getName());
            }
            if (field.getType() == null) {
                throw new BadRequestException("Custom field type is required for " + field.getName());
            }
            if (!names.add(field.getName())) {
                throw new BadRequestException("Duplicate custom field name: " + field.getName());
            }
            if (field.getType() == CustomFieldType.SELECT) {
                if (field.getOptions() == null || field.getOptions().isEmpty()) {
                    throw new BadRequestException("SELECT field " + field.getName() + " requires options");
                }
            }
        }
    }

    public void validateValues(List<CustomFieldDefinition> definitions, Map<String, Object> values) {
        Map<String, Object> submitted = values != null ? values : Map.of();
        Set<String> allowed = new HashSet<>();
        for (CustomFieldDefinition field : definitions) {
            allowed.add(field.getName());
            Object raw = submitted.get(field.getName());
            boolean missing = raw == null || (raw instanceof String s && s.isBlank());
            if (field.isRequired() && missing) {
                throw new BadRequestException("Required custom field missing: " + field.getName());
            }
            if (missing) {
                continue;
            }
            switch (field.getType()) {
                case TEXT -> {
                    if (!(raw instanceof String)) {
                        throw new BadRequestException("Field " + field.getName() + " must be text");
                    }
                }
                case NUMBER -> {
                    if (!(raw instanceof Number) && !isNumericString(raw)) {
                        throw new BadRequestException("Field " + field.getName() + " must be a number");
                    }
                }
                case SELECT -> {
                    String value = String.valueOf(raw);
                    if (!field.getOptions().contains(value)) {
                        throw new BadRequestException(
                                "Field " + field.getName() + " must be one of " + field.getOptions());
                    }
                }
            }
        }
        for (String key : submitted.keySet()) {
            if (!allowed.contains(key)) {
                throw new BadRequestException("Unknown custom field: " + key);
            }
        }
    }

    private boolean isNumericString(Object raw) {
        if (!(raw instanceof String s)) {
            return false;
        }
        try {
            Double.parseDouble(s);
            return true;
        } catch (NumberFormatException ex) {
            return false;
        }
    }
}
