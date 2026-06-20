package com.ehtp.kanban_backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class ProfileUpdateRequestDTO {
    @NotBlank
    private String name;

    @Email
    @NotBlank
    private String email;

    private String company;

    private List<Long> skillIds = new ArrayList<>();
}
