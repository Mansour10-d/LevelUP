package com.ehtp.kanban_backend.service;

import com.ehtp.kanban_backend.dto.SkillDTO;
import com.ehtp.kanban_backend.model.Skill;
import com.ehtp.kanban_backend.repository.SkillRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SkillService {
    private final SkillRepository skillRepository;

    public SkillService(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    public List<SkillDTO> getAllSkills() {
        return skillRepository.findAll().stream()
                .sorted((a, b) -> a.getName().compareToIgnoreCase(b.getName()))
                .map(SkillDTO::from)
                .toList();
    }

    @Configuration
    static class SkillSeedConfiguration {
        @Bean
        CommandLineRunner seedDefaultSkills(SkillRepository skillRepository) {
            return args -> {
                for (String name : List.of("React", "TypeScript", "Spring Boot", "PostgreSQL", "DevOps", "QA", "UX", "Product")) {
                    skillRepository.findByNameIgnoreCase(name).orElseGet(() -> {
                        Skill skill = new Skill();
                        skill.setName(name);
                        return skillRepository.save(skill);
                    });
                }
            };
        }
    }
}
