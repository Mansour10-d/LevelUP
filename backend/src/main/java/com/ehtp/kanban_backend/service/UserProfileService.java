package com.ehtp.kanban_backend.service;

import com.ehtp.kanban_backend.dto.ProfileUpdateRequestDTO;
import com.ehtp.kanban_backend.dto.UserDTO;
import com.ehtp.kanban_backend.model.Skill;
import com.ehtp.kanban_backend.model.User;
import com.ehtp.kanban_backend.repository.SkillRepository;
import com.ehtp.kanban_backend.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class UserProfileService {
    private final AuthorizationService authorizationService;
    private final UserRepository userRepository;
    private final SkillRepository skillRepository;

    public UserProfileService(
            AuthorizationService authorizationService,
            UserRepository userRepository,
            SkillRepository skillRepository
    ) {
        this.authorizationService = authorizationService;
        this.userRepository = userRepository;
        this.skillRepository = skillRepository;
    }

    @Transactional
    public UserDTO updateCurrentUserProfile(ProfileUpdateRequestDTO dto) {
        User user = authorizationService.currentUser();
        String email = dto.getEmail().trim().toLowerCase();
        userRepository.findByEmail(email)
                .filter(existing -> existing.getId() != user.getId())
                .ifPresent(existing -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
                });

        List<Long> requestedIds = dto.getSkillIds() == null ? List.of() : dto.getSkillIds();
        Set<Long> uniqueIds = new LinkedHashSet<>(requestedIds);
        List<Skill> selectedSkills = uniqueIds.isEmpty() ? List.of() : skillRepository.findByIdIn(uniqueIds);
        if (selectedSkills.size() != uniqueIds.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "One or more selected skills do not exist");
        }

        user.setFullName(dto.getName().trim());
        user.setEmail(email);
        user.setCompany(dto.getCompany() == null ? "" : dto.getCompany().trim());
        user.getSkills().clear();
        user.getSkills().addAll(selectedSkills);

        return UserDTO.from(userRepository.save(user));
    }
}
