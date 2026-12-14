package com.devconnect.DevConnect.dto.developer;

import jakarta.validation.constraints.NotBlank;

// Create requests require these values; PATCH retains its separate presence rules.
public class CreateDeveloperRequestDTO extends DeveloperRequestDTO {

    @Override
    @NotBlank(message = "name is required")
    public String getName() {
        return super.getName();
    }

    @Override
    @NotBlank(message = "email is required")
    public String getEmail() {
        return super.getEmail();
    }

    @Override
    @NotBlank(message = "phoneNumber is required")
    public String getPhoneNumber() {
        return super.getPhoneNumber();
    }

    @Override
    @NotBlank(message = "bio is required")
    public String getBio() {
        return super.getBio();
    }
}
