package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillResolver skillResolver;

    public DeveloperServiceImpl(DeveloperRepository developerRepository, SkillResolver skillResolver) {
        this.developerRepository = developerRepository;
        this.skillResolver = skillResolver;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getAllDevelopers() {
        return developerRepository.findAll()
                .stream()
                .map(DeveloperResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public DeveloperResponseDTO getDeveloperByID(Long developerId) {
        Developer developer = findDeveloperOrThrow(developerId);
        return DeveloperResponseDTO.from(developer);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getDevelopersBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            throw new IllegalArgumentException("Skill query parameter must not be blank");
        }
        return developerRepository.findDevelopersBySkill(skill.trim())
                .stream()
                .map(DeveloperResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public DeveloperResponseDTO addDeveloper(CreateDeveloperRequestDTO requestDTO) {
        String githubUrl = normalizeBlankToNull(requestDTO.getGitHubUrl());
        String linkedInUrl = normalizeBlankToNull(requestDTO.getLinkedInUrl());
        String city = normalizeBlankToNull(requestDTO.getCity());

        validateUniqueFieldsForCreate(requestDTO.getEmail(), requestDTO.getPhoneNumber(), githubUrl, linkedInUrl);

        Developer newDeveloper = new Developer();
        newDeveloper.setName(requestDTO.getName().trim());
        newDeveloper.setEmail(requestDTO.getEmail().trim());
        newDeveloper.setPhoneNumber(requestDTO.getPhoneNumber().trim());
        newDeveloper.setBio(requestDTO.getBio().trim());
        newDeveloper.setCity(city);
        newDeveloper.setYearsOfExperience(requestDTO.getYearsOfExperience());
        newDeveloper.setGithubInURL(githubUrl);
        newDeveloper.setLinkedInURL(linkedInUrl);
        newDeveloper.setSkills(skillResolver.resolveSkills(requestDTO.getSkills()));

        Developer savedDeveloper = developerRepository.save(newDeveloper);
        return DeveloperResponseDTO.from(savedDeveloper);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO replaceDeveloper(Long developerId, UpdateDeveloperRequestDTO requestDTO) {
        Developer existing = findDeveloperOrThrow(developerId);

        String githubUrl = normalizeBlankToNull(requestDTO.getGitHubUrl());
        String linkedInUrl = normalizeBlankToNull(requestDTO.getLinkedInUrl());
        String city = normalizeBlankToNull(requestDTO.getCity());

        validateUniqueFieldsForUpdate(developerId, requestDTO.getEmail(), requestDTO.getPhoneNumber(), githubUrl, linkedInUrl);

        existing.setName(requestDTO.getName().trim());
        existing.setEmail(requestDTO.getEmail().trim());
        existing.setPhoneNumber(requestDTO.getPhoneNumber().trim());
        existing.setBio(requestDTO.getBio().trim());
        existing.setCity(city);
        existing.setYearsOfExperience(requestDTO.getYearsOfExperience());
        existing.setGithubInURL(githubUrl);
        existing.setLinkedInURL(linkedInUrl);
        existing.setSkills(skillResolver.resolveSkills(requestDTO.getSkills()));

        Developer saved = developerRepository.save(existing);
        return DeveloperResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO updateDeveloper(Long developerId, PatchDeveloperRequestDTO requestDTO) {
        Developer existing = findDeveloperOrThrow(developerId);

        if (requestDTO.isNamePresent()) {
            existing.setName(requireNonBlank(requestDTO.getName(), "name"));
        }

        if (requestDTO.isEmailPresent()) {
            String email = requireNonBlank(requestDTO.getEmail(), "email");
            if (developerRepository.existsByEmailAndDeveloperIdNot(email, developerId)) {
                throw new DuplicateResourceException("Developer", "Email", email);
            }
            existing.setEmail(email);
        }

        if (requestDTO.isPhoneNumberPresent()) {
            String phone = requireNonBlank(requestDTO.getPhoneNumber(), "phoneNumber");
            if (developerRepository.existsByPhoneNumberAndDeveloperIdNot(phone, developerId)) {
                throw new DuplicateResourceException("Developer", "Phone Number", phone);
            }
            existing.setPhoneNumber(phone);
        }

        if (requestDTO.isBioPresent()) {
            existing.setBio(requireNonBlank(requestDTO.getBio(), "bio"));
        }

        if (requestDTO.isCityPresent()) {
            existing.setCity(normalizeBlankToNull(requestDTO.getCity()));
        }

        if (requestDTO.isYearsOfExperiencePresent()) {
            if (requestDTO.getYearsOfExperience() == null) {
                throw new IllegalArgumentException("yearsOfExperience must not be null");
            }
            existing.setYearsOfExperience(requestDTO.getYearsOfExperience());
        }

        if (requestDTO.isGitHubUrlPresent()) {
            String githubUrl = normalizeBlankToNull(requestDTO.getGitHubUrl());
            if (githubUrl != null && developerRepository.existsByGithubInURLAndDeveloperIdNot(githubUrl, developerId)) {
                throw new DuplicateResourceException("Developer", "GitHub URL", githubUrl);
            }
            existing.setGithubInURL(githubUrl);
        }

        if (requestDTO.isLinkedInUrlPresent()) {
            String linkedInUrl = normalizeBlankToNull(requestDTO.getLinkedInUrl());
            if (linkedInUrl != null && developerRepository.existsByLinkedInURLAndDeveloperIdNot(linkedInUrl, developerId)) {
                throw new DuplicateResourceException("Developer", "LinkedIn URL", linkedInUrl);
            }
            existing.setLinkedInURL(linkedInUrl);
        }

        if (requestDTO.isSkillsPresent()) {
            existing.setSkills(skillResolver.resolveSkills(requestDTO.getSkills()));
        }

        Developer saved = developerRepository.save(existing);
        return DeveloperResponseDTO.from(saved);
    }

    private Developer findDeveloperOrThrow(Long developerId) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer", "developerId", developerId));
    }

    private void validateUniqueFieldsForCreate(String email, String phoneNumber, String githubUrl, String linkedInUrl) {
        String trimmedEmail = email.trim();
        String trimmedPhone = phoneNumber.trim();

        if (developerRepository.existsByEmail(trimmedEmail)) {
            throw new DuplicateResourceException("Developer", "Email", trimmedEmail);
        }
        if (developerRepository.existsByPhoneNumber(trimmedPhone)) {
            throw new DuplicateResourceException("Developer", "Phone Number", trimmedPhone);
        }
        if (githubUrl != null && developerRepository.existsByGithubInURL(githubUrl)) {
            throw new DuplicateResourceException("Developer", "GitHub URL", githubUrl);
        }
        if (linkedInUrl != null && developerRepository.existsByLinkedInURL(linkedInUrl)) {
            throw new DuplicateResourceException("Developer", "LinkedIn URL", linkedInUrl);
        }
    }

    private void validateUniqueFieldsForUpdate(
            Long developerId, String email, String phoneNumber, String githubUrl, String linkedInUrl) {
        String trimmedEmail = email.trim();
        String trimmedPhone = phoneNumber.trim();

        if (developerRepository.existsByEmailAndDeveloperIdNot(trimmedEmail, developerId)) {
            throw new DuplicateResourceException("Developer", "Email", trimmedEmail);
        }
        if (developerRepository.existsByPhoneNumberAndDeveloperIdNot(trimmedPhone, developerId)) {
            throw new DuplicateResourceException("Developer", "Phone Number", trimmedPhone);
        }
        if (githubUrl != null && developerRepository.existsByGithubInURLAndDeveloperIdNot(githubUrl, developerId)) {
            throw new DuplicateResourceException("Developer", "GitHub URL", githubUrl);
        }
        if (linkedInUrl != null && developerRepository.existsByLinkedInURLAndDeveloperIdNot(linkedInUrl, developerId)) {
            throw new DuplicateResourceException("Developer", "LinkedIn URL", linkedInUrl);
        }
    }

    private String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be null or blank");
        }
        return value.trim();
    }

    private String normalizeBlankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
