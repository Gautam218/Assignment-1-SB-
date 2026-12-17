package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Shared helper component for resolving and persisting {@link Skill} entities by name.
 */
@Component
public class SkillResolver {

    private static final String DEFAULT_SKILL_CATEGORY = "Technical";

    private final SkillRepository skillRepository;

    public SkillResolver(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    public List<Skill> resolveSkills(List<String> skillNames) {
        if (skillNames == null || skillNames.isEmpty()) {
            return new ArrayList<>();
        }

        // Deduplicate case-insensitively while preserving order
        Map<String, String> uniqueNames = new LinkedHashMap<>();
        for (String rawName : skillNames) {
            if (rawName != null) {
                String trimmed = rawName.trim();
                if (!trimmed.isEmpty()) {
                    uniqueNames.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
                }
            }
        }

        List<Skill> resolved = new ArrayList<>(uniqueNames.size());
        for (String skillName : uniqueNames.values()) {
            Skill skill = skillRepository.findByNameIgnoreCase(skillName)
                    .orElseGet(() -> skillRepository.save(new Skill(skillName, DEFAULT_SKILL_CATEGORY)));
            resolved.add(skill);
        }
        return resolved;
    }
}
