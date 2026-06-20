package com.ehtp.kanban_backend.dto;

import com.ehtp.kanban_backend.model.User;

import java.util.List;

public record UserDTO(
        Long id,
        String email,
        String fullName,
        User.Role role,
        Integer capacityPoints,
        String company,
        List<SkillDTO> skills
) {
    public static UserDTO from(User user) {
        return new UserDTO(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getCapacityPoints(),
                user.getCompany(),
                user.getSkills().stream()
                        .map(SkillDTO::from)
                        .sorted((a, b) -> a.name().compareToIgnoreCase(b.name()))
                        .toList()
        );
    }
}
