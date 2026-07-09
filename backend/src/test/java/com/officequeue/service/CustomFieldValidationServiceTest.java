package com.officequeue.service;

import com.officequeue.exception.BadRequestException;
import com.officequeue.model.CustomFieldDefinition;
import com.officequeue.model.CustomFieldType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CustomFieldValidationServiceTest {

    private final CustomFieldValidationService service = new CustomFieldValidationService();

    @Test
    void acceptsValidValues() {
        List<CustomFieldDefinition> defs = List.of(
                new CustomFieldDefinition("vm", "VM version", CustomFieldType.TEXT, List.of(), true),
                new CustomFieldDefinition("part", "Part", CustomFieldType.SELECT, List.of("A", "B"), true),
                new CustomFieldDefinition("score", "Score", CustomFieldType.NUMBER, List.of(), false));

        assertDoesNotThrow(() -> service.validateValues(defs, Map.of(
                "vm", "ubuntu-22",
                "part", "A",
                "score", 3)));
    }

    @Test
    void rejectsMissingRequired() {
        List<CustomFieldDefinition> defs = List.of(
                new CustomFieldDefinition("vm", "VM version", CustomFieldType.TEXT, List.of(), true));
        assertThrows(BadRequestException.class, () -> service.validateValues(defs, Map.of()));
    }

    @Test
    void rejectsInvalidSelect() {
        List<CustomFieldDefinition> defs = List.of(
                new CustomFieldDefinition("part", "Part", CustomFieldType.SELECT, List.of("A", "B"), true));
        assertThrows(BadRequestException.class, () -> service.validateValues(defs, Map.of("part", "C")));
    }

    @Test
    void rejectsUnknownField() {
        List<CustomFieldDefinition> defs = List.of(
                new CustomFieldDefinition("vm", "VM", CustomFieldType.TEXT, List.of(), false));
        assertThrows(BadRequestException.class, () -> service.validateValues(defs, Map.of("extra", "x")));
    }

    @Test
    void selectDefinitionRequiresOptions() {
        List<CustomFieldDefinition> defs = List.of(
                new CustomFieldDefinition("part", "Part", CustomFieldType.SELECT, List.of(), true));
        assertThrows(BadRequestException.class, () -> service.validateDefinitions(defs));
    }
}
