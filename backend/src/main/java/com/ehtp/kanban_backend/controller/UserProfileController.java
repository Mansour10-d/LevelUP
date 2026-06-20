package com.ehtp.kanban_backend.controller;

import com.ehtp.kanban_backend.dto.ProfileUpdateRequestDTO;
import com.ehtp.kanban_backend.dto.UserDTO;
import com.ehtp.kanban_backend.service.UserProfileService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserProfileController {
    private final UserProfileService userProfileService;

    public UserProfileController(UserProfileService userProfileService) {
        this.userProfileService = userProfileService;
    }

    @PutMapping("/profile")
    public UserDTO updateProfile(@Valid @RequestBody ProfileUpdateRequestDTO dto) {
        return userProfileService.updateCurrentUserProfile(dto);
    }
}
