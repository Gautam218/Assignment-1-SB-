package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.ProjectStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Request DTO for partial update (PATCH) of a Project resource.
 * <p>
 * Uses Jackson setter field-presence tracking:
 * - Omitted fields retain their existing database values.
 * - Explicit {@code null} on required fields ({@code title}, {@code description}, {@code status}, {@code ownerId})
 *   is rejected with HTTP 400 Bad Request.
 * - Explicit {@code null} or empty list on {@code memberIds} clears non-owner contributor memberships.
 * - Explicit {@code null} or empty list on {@code skills} clears project skills.
 */
public class PatchProjectRequestDTO {

    @Size(min = 2, max = 150, message = "Title must be between 2 and 150 characters")
    private String title;
    private boolean titlePresent;

    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    private String description;
    private boolean descriptionPresent;

    private ProjectStatus status;
    private boolean statusPresent;

    private Long ownerId;
    private boolean ownerIdPresent;

    private List<@NotNull(message = "Member ID must not be null") Long> memberIds;
    private boolean memberIdsPresent;

    private List<@NotBlank(message = "Skill name must not be blank") String> skills;
    private boolean skillsPresent;

    public PatchProjectRequestDTO() {
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
        this.titlePresent = true;
    }

    public boolean isTitlePresent() {
        return titlePresent;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
        this.descriptionPresent = true;
    }

    public boolean isDescriptionPresent() {
        return descriptionPresent;
    }

    public ProjectStatus getStatus() {
        return status;
    }

    public void setStatus(ProjectStatus status) {
        this.status = status;
        this.statusPresent = true;
    }

    public boolean isStatusPresent() {
        return statusPresent;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        this.ownerIdPresent = true;
    }

    public boolean isOwnerIdPresent() {
        return ownerIdPresent;
    }

    public List<Long> getMemberIds() {
        return memberIds;
    }

    public void setMemberIds(List<Long> memberIds) {
        this.memberIds = memberIds;
        this.memberIdsPresent = true;
    }

    public boolean isMemberIdsPresent() {
        return memberIdsPresent;
    }

    public List<String> getSkills() {
        return skills;
    }

    public void setSkills(List<String> skills) {
        this.skills = skills;
        this.skillsPresent = true;
    }

    public boolean isSkillsPresent() {
        return skillsPresent;
    }
}
