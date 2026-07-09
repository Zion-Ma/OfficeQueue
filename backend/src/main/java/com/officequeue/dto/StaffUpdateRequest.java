package com.officequeue.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class StaffUpdateRequest {
    public enum Action {
        ADD,
        REMOVE
    }

    @NotBlank
    @Email
    private String email;

    @NotNull
    private Action action;

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Action getAction() {
        return action;
    }

    public void setAction(Action action) {
        this.action = action;
    }
}
