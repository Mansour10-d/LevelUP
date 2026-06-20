package com.ehtp.kanban_backend.security;

import com.ehtp.kanban_backend.model.ProjectRole;
import com.ehtp.kanban_backend.model.Projet;
import com.ehtp.kanban_backend.model.User;
import com.ehtp.kanban_backend.repository.ProjetRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component("projectSecurity")
public class ProjectSecurityEvaluator {

    private final ProjetRepository projetRepository;

    public ProjectSecurityEvaluator(ProjetRepository projetRepository) {
        this.projetRepository = projetRepository;
    }

    public boolean hasRole(Long projectId, String roleStr) {
        if (projectId == null) {
            return false;
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }
        String email = authentication.getName();
        Optional<Projet> projectOpt = projetRepository.findById(projectId);
        if (projectOpt.isEmpty()) {
            return false;
        }
        Projet project = projectOpt.get();
        
        ProjectRole userRole = null;
        if (project.getOwner() != null && project.getOwner().getEmail().equalsIgnoreCase(email)) {
            userRole = ProjectRole.OWNER;
        } else if (project.getMembers() != null && project.getMembers().stream().anyMatch(m -> m.getEmail().equalsIgnoreCase(email))) {
            userRole = ProjectRole.MEMBER;
        }

        if (userRole == null) {
            return false;
        }

        ProjectRole requiredRole;
        try {
            requiredRole = ProjectRole.valueOf(roleStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            return false;
        }

        if (requiredRole == ProjectRole.OWNER) {
            return userRole == ProjectRole.OWNER;
        } else if (requiredRole == ProjectRole.MEMBER) {
            return userRole == ProjectRole.OWNER || userRole == ProjectRole.MEMBER;
        } else if (requiredRole == ProjectRole.VIEWER) {
            return userRole == ProjectRole.OWNER || userRole == ProjectRole.MEMBER || userRole == ProjectRole.VIEWER;
        }
        return false;
    }
}
