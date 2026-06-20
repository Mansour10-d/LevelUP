package com.ehtp.kanban_backend.repository;

import com.ehtp.kanban_backend.model.Skill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SkillRepository extends JpaRepository<Skill, Long> {
    Optional<Skill> findByNameIgnoreCase(String name);
    List<Skill> findByIdIn(Collection<Long> ids);
}
