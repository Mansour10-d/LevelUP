package com.ehtp.kanban_backend.service;

import com.ehtp.kanban_backend.model.ProjectRole;
import com.ehtp.kanban_backend.model.Projet;
import com.ehtp.kanban_backend.model.User;
import com.ehtp.kanban_backend.repository.ProjetRepository;
import com.ehtp.kanban_backend.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthorizationService {
    private final UserRepository userRepository;
    private final ProjetRepository projetRepository;

    public AuthorizationService(UserRepository userRepository, ProjetRepository projetRepository) {
        this.userRepository = userRepository;
        this.projetRepository = projetRepository;
    }

    public User currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getName() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        }
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authenticated user not found"));
    }

    public ProjectRole getProjectRole(Long projectId) {
        User user = currentUser();
        Projet project = projetRepository.findById(projectId).orElse(null);
        if (project == null) return null;
        if (project.getOwner() != null && project.getOwner().getId() == user.getId()) {
            return ProjectRole.OWNER;
        }
        if (project.getMembers() != null && project.getMembers().stream().anyMatch(m -> m.getId() == user.getId())) {
            return ProjectRole.MEMBER;
        }
        return null;
    }

    public User requireProjectOwner(Long projectId) {
        User user = currentUser();
        ProjectRole role = getProjectRole(projectId);
        if (role != ProjectRole.OWNER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only Project OWNER can perform this action");
        }
        return user;
    }

    public User requireProjectEditor(Long projectId) {
        User user = currentUser();
        ProjectRole role = getProjectRole(projectId);
        if (role != ProjectRole.OWNER && role != ProjectRole.MEMBER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only OWNER or MEMBER can perform this action");
        }
        return user;
    }

    public User requireProjectViewer(Long projectId) {
        User user = currentUser();
        ProjectRole role = getProjectRole(projectId);
        if (role == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User is not a member of this project");
        }
        return user;
    }

    public User requireProjectEditor(Projet project) {
        return requireProjectEditor(project.getId());
    }

    public User requireOwner() {
        User user = currentUser();
        if (user.getRole() != User.Role.OWNER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only OWNER can perform this action");
        }
        return user;
    }
}
