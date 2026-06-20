package com.ehtp.kanban_backend.controller;

import com.ehtp.kanban_backend.dto.SkillDTO;
import com.ehtp.kanban_backend.service.SkillService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/skills")
public class SkillController {
    private final SkillService skillService;

    public SkillController(SkillService skillService) {
        this.skillService = skillService;
    }

    @GetMapping
    public List<SkillDTO> getSkills() {
        return skillService.getAllSkills();
    }
}
