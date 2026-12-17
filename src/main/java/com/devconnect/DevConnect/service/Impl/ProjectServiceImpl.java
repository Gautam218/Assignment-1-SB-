package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.MemberRole;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectStatus;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;
    private final SkillResolver skillResolver;

    public ProjectServiceImpl(
            ProjectRepository projectRepository,
            DeveloperRepository developerRepository,
            SkillResolver skillResolver) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
        this.skillResolver = skillResolver;
    }

    @Override
    @Transactional
    public ProjectResponseDTO createProject(CreateProjectRequestDTO requestDTO) {
        String title = requestDTO.getTitle().trim();
        Developer owner = findDeveloperOrThrow(requestDTO.getOwnerId());

        if (projectRepository.existsByTitleIgnoreCaseAndOwnerDeveloperId(title, owner.getDeveloperId())) {
            throw new DuplicateResourceException("Project", "title", title);
        }

        Project project = new Project();
        project.setTitle(title);
        project.setDescription(requestDTO.getDescription().trim());
        project.setStatus(requestDTO.getStatus() != null ? requestDTO.getStatus() : ProjectStatus.OPEN);
        project.setOwner(owner);
        project.setSkills(skillResolver.resolveSkills(requestDTO.getSkills()));

        syncProjectMembers(project, owner, requestDTO.getMemberIds());

        Project saved = projectRepository.save(project);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getAllProjects() {
        return projectRepository.findAll()
                .stream()
                .map(ProjectResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectResponseDTO getProjectById(Long projectId) {
        Project project = findProjectOrThrow(projectId);
        return ProjectResponseDTO.from(project);
    }

    @Override
    @Transactional
    public ProjectResponseDTO replaceProject(Long projectId, UpdateProjectRequestDTO requestDTO) {
        Project existing = findProjectOrThrow(projectId);
        String title = requestDTO.getTitle().trim();
        Developer owner = findDeveloperOrThrow(requestDTO.getOwnerId());

        if (projectRepository.existsByTitleIgnoreCaseAndOwnerDeveloperIdAndProjectIdNot(
                title, owner.getDeveloperId(), projectId)) {
            throw new DuplicateResourceException("Project", "title", title);
        }

        existing.setTitle(title);
        existing.setDescription(requestDTO.getDescription().trim());
        existing.setStatus(requestDTO.getStatus());
        existing.setOwner(owner);
        existing.setSkills(skillResolver.resolveSkills(requestDTO.getSkills()));

        syncProjectMembers(existing, owner, requestDTO.getMemberIds());

        Project saved = projectRepository.save(existing);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public ProjectResponseDTO updateProject(Long projectId, PatchProjectRequestDTO requestDTO) {
        Project existing = findProjectOrThrow(projectId);

        if (requestDTO.isTitlePresent()) {
            existing.setTitle(requireNonBlank(requestDTO.getTitle(), "title"));
        }

        if (requestDTO.isDescriptionPresent()) {
            existing.setDescription(requireNonBlank(requestDTO.getDescription(), "description"));
        }

        if (requestDTO.isStatusPresent()) {
            if (requestDTO.getStatus() == null) {
                throw new IllegalArgumentException("status must not be null");
            }
            existing.setStatus(requestDTO.getStatus());
        }

        Developer resolvedOwner = existing.getOwner();
        if (requestDTO.isOwnerIdPresent()) {
            if (requestDTO.getOwnerId() == null) {
                throw new IllegalArgumentException("ownerId must not be null");
            }
            resolvedOwner = findDeveloperOrThrow(requestDTO.getOwnerId());
            existing.setOwner(resolvedOwner);
        }

        if (requestDTO.isTitlePresent() || requestDTO.isOwnerIdPresent()) {
            if (projectRepository.existsByTitleIgnoreCaseAndOwnerDeveloperIdAndProjectIdNot(
                    existing.getTitle(), resolvedOwner.getDeveloperId(), projectId)) {
                throw new DuplicateResourceException("Project", "title", existing.getTitle());
            }
        }

        if (requestDTO.isSkillsPresent()) {
            existing.setSkills(skillResolver.resolveSkills(requestDTO.getSkills()));
        }

        if (requestDTO.isMemberIdsPresent()) {
            syncProjectMembers(existing, resolvedOwner, requestDTO.getMemberIds());
        } else if (requestDTO.isOwnerIdPresent()) {
            // Preserve existing contributor memberships while updating OWNER membership
            List<Long> existingContributors = existing.getMembers().stream()
                    .filter(pm -> pm.getMemberRole() != MemberRole.OWNER)
                    .map(pm -> pm.getDeveloper().getDeveloperId())
                    .collect(Collectors.toList());
            syncProjectMembers(existing, resolvedOwner, existingContributors);
        }

        Project saved = projectRepository.save(existing);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            throw new IllegalArgumentException("Skill query parameter must not be blank");
        }
        return projectRepository.findProjectsBySkill(skill.trim())
                .stream()
                .map(ProjectResponseDTO::from)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResourceNotFoundException("Developer", "developerId", developerId);
        }
        return projectRepository.findProjectsByDeveloperId(developerId)
                .stream()
                .map(ProjectResponseDTO::from)
                .collect(Collectors.toList());
    }

    /**
     * Synchronizes {@code project.members} in place so unique constraint (project_id, developer_id)
     * is never violated during updates.
     */
    private void syncProjectMembers(Project project, Developer owner, List<Long> memberIds) {
        Map<Long, Developer> targetDevelopers = new LinkedHashMap<>();
        Map<Long, MemberRole> targetRoles = new LinkedHashMap<>();

        targetDevelopers.put(owner.getDeveloperId(), owner);
        targetRoles.put(owner.getDeveloperId(), MemberRole.OWNER);

        if (memberIds != null) {
            for (Long memberId : memberIds) {
                if (memberId != null && !targetDevelopers.containsKey(memberId)) {
                    Developer memberDev = findDeveloperOrThrow(memberId);
                    targetDevelopers.put(memberId, memberDev);
                    targetRoles.put(memberId, MemberRole.CONTRIBUTOR);
                }
            }
        }

        List<ProjectMember> currentMembers = project.getMembers();
        if (currentMembers == null) {
            currentMembers = new ArrayList<>();
            project.setMembers(currentMembers);
        }

        Iterator<ProjectMember> iterator = currentMembers.iterator();
        boolean removedAny = false;
        while (iterator.hasNext()) {
            ProjectMember existingMember = iterator.next();
            Long devId = existingMember.getDeveloper().getDeveloperId();
            if (!targetRoles.containsKey(devId)) {
                iterator.remove();
                removedAny = true;
            } else {
                existingMember.setMemberRole(targetRoles.get(devId));
            }
        }

        if (removedAny && project.getProjectId() != null) {
            // Flush deletes before inserting any new rows with overlapping developer/project pairs
            projectRepository.flush();
        }

        for (Map.Entry<Long, Developer> entry : targetDevelopers.entrySet()) {
            Long devId = entry.getKey();
            boolean alreadyPresent = currentMembers.stream()
                    .anyMatch(pm -> pm.getDeveloper().getDeveloperId().equals(devId));
            if (!alreadyPresent) {
                ProjectMember newMember = new ProjectMember();
                newMember.setProject(project);
                newMember.setDeveloper(entry.getValue());
                newMember.setMemberRole(targetRoles.get(devId));
                currentMembers.add(newMember);
            }
        }
    }

    private Project findProjectOrThrow(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "projectId", projectId));
    }

    private Developer findDeveloperOrThrow(Long developerId) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer", "developerId", developerId));
    }

    private String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be null or blank");
        }
        return value.trim();
    }
}
