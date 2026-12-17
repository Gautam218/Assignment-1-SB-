package com.devconnect.DevConnect.dto.developer;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.*;

import java.util.List;

/**
 * Request DTO for partial update (PATCH) of a Developer resource.
 * <p>
 * Tracks field presence using boolean flags set inside Jackson setters:
 * - Omitted fields retain their existing database values.
 * - Explicit {@code null} on optional fields ({@code city}, {@code gitHubUrl}, {@code linkedInUrl}, {@code skills})
 *   clears the field (or clears skills).
 * - Explicit {@code null} on required fields ({@code name}, {@code email}, {@code phoneNumber}, {@code bio},
 *   {@code yearsOfExperience}) is rejected with HTTP 400 Bad Request.
 */
public class PatchDeveloperRequestDTO {

    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    private String name;
    private boolean namePresent;

    @Email(message = "Email must be a valid email address")
    private String email;
    private boolean emailPresent;

    @Pattern(
            regexp = "^[+]?[0-9\\-\\s]{7,20}$",
            message = "Phone number must be 7 to 20 characters and contain only digits, spaces, hyphens, or a leading +"
    )
    private String phoneNumber;
    private boolean phoneNumberPresent;

    @Size(max = 2000, message = "Bio must not exceed 2000 characters")
    private String bio;
    private boolean bioPresent;

    @Size(max = 100, message = "City must not exceed 100 characters")
    private String city;
    private boolean cityPresent;

    @Min(value = 0, message = "Years of experience cannot be negative")
    @Max(value = 60, message = "Years of experience cannot exceed 60")
    private Double yearsOfExperience;
    private boolean yearsOfExperiencePresent;

    @JsonAlias("githubUrl")
    @Pattern(
            regexp = "^(https?://(www\\.)?github\\.com/)?[a-zA-Z0-9]([a-zA-Z0-9-]{0,37}[a-zA-Z0-9])?/?$",
            message = "GitHub handle/URL must be a valid GitHub username or profile URL"
    )
    private String gitHubUrl;
    private boolean gitHubUrlPresent;

    @JsonAlias("linkedinUrl")
    @Size(max = 255, message = "LinkedIn URL must not exceed 255 characters")
    private String linkedInUrl;
    private boolean linkedInUrlPresent;

    private List<@NotBlank(message = "Skill name must not be blank") String> skills;
    private boolean skillsPresent;

    public PatchDeveloperRequestDTO() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
        this.namePresent = true;
    }

    public boolean isNamePresent() {
        return namePresent;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
        this.emailPresent = true;
    }

    public boolean isEmailPresent() {
        return emailPresent;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
        this.phoneNumberPresent = true;
    }

    public boolean isPhoneNumberPresent() {
        return phoneNumberPresent;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
        this.bioPresent = true;
    }

    public boolean isBioPresent() {
        return bioPresent;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
        this.cityPresent = true;
    }

    public boolean isCityPresent() {
        return cityPresent;
    }

    public Double getYearsOfExperience() {
        return yearsOfExperience;
    }

    public void setYearsOfExperience(Double yearsOfExperience) {
        this.yearsOfExperience = yearsOfExperience;
        this.yearsOfExperiencePresent = true;
    }

    public boolean isYearsOfExperiencePresent() {
        return yearsOfExperiencePresent;
    }

    public String getGitHubUrl() {
        return gitHubUrl;
    }

    public void setGitHubUrl(String gitHubUrl) {
        this.gitHubUrl = gitHubUrl;
        this.gitHubUrlPresent = true;
    }

    public boolean isGitHubUrlPresent() {
        return gitHubUrlPresent;
    }

    public String getLinkedInUrl() {
        return linkedInUrl;
    }

    public void setLinkedInUrl(String linkedInUrl) {
        this.linkedInUrl = linkedInUrl;
        this.linkedInUrlPresent = true;
    }

    public boolean isLinkedInUrlPresent() {
        return linkedInUrlPresent;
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
