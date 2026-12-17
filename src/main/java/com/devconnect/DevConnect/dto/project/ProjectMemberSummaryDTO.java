package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.MemberRole;
import com.devconnect.DevConnect.model.ProjectMember;

import java.time.LocalDateTime;

/**
 * Bounded summary representation of a ProjectMember inside {@link ProjectResponseDTO}.
 */
public class ProjectMemberSummaryDTO {

    private Long developerId;
    private String name;
    private String email;
    private MemberRole role;
    private LocalDateTime joinedAt;

    public ProjectMemberSummaryDTO() {
    }

    public static ProjectMemberSummaryDTO from(ProjectMember member) {
        if (member == null) {
            return null;
        }
        ProjectMemberSummaryDTO dto = new ProjectMemberSummaryDTO();
        if (member.getDeveloper() != null) {
            dto.developerId = member.getDeveloper().getDeveloperId();
            dto.name = member.getDeveloper().getName();
            dto.email = member.getDeveloper().getEmail();
        }
        dto.role = member.getMemberRole();
        dto.joinedAt = member.getJoinedAt();
        return dto;
    }

    public Long getDeveloperId() {
        return developerId;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public MemberRole getRole() {
        return role;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }
}
