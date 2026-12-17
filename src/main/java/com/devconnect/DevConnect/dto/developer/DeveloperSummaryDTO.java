package com.devconnect.DevConnect.dto.developer;

import com.devconnect.DevConnect.model.Developer;

/**
 * Bounded summary representation of a Developer used inside Project responses
 * to prevent recursive JSON serialization and avoid exposing full entity graphs.
 */
public class DeveloperSummaryDTO {

    private Long id;
    private String name;
    private String email;

    public DeveloperSummaryDTO() {
    }

    public static DeveloperSummaryDTO from(Developer developer) {
        if (developer == null) {
            return null;
        }
        DeveloperSummaryDTO dto = new DeveloperSummaryDTO();
        dto.id = developer.getDeveloperId();
        dto.name = developer.getName();
        dto.email = developer.getEmail();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }
}
