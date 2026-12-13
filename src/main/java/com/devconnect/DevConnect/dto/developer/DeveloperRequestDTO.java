package com.devconnect.DevConnect.dto.developer;

import java.util.ArrayList;
import java.util.List;

public class DeveloperRequestDTO {
    private final java.util.Set<String> suppliedFields = new java.util.HashSet<>();

    private String name;

    private String email;

    private String phoneNumber;

    private String bio;

    private String city;

    private Double yearsOfExperience;

    private String gitHubUrl;

    private String linkedInUrl;

    private List<Long> skillIds = new ArrayList<>();

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
        suppliedFields.add("name");
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
        suppliedFields.add("email");
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
        suppliedFields.add("phoneNumber");
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
        suppliedFields.add("bio");
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
        suppliedFields.add("city");
    }

    public Double getYearsOfExperience() {
        return yearsOfExperience;
    }

    public void setYearsOfExperience(Double yearsOfExperience) {
        this.yearsOfExperience = yearsOfExperience;
        suppliedFields.add("yearsOfExperience");
    }

    public String getGitHubUrl() {
        return gitHubUrl;
    }

    public void setGitHubUrl(String gitHubUrl) {
        this.gitHubUrl = gitHubUrl;
        suppliedFields.add("gitHubUrl");
    }

    public String getLinkedInUrl() {
        return linkedInUrl;
    }

    public void setLinkedInUrl(String linkedInUrl) {
        this.linkedInUrl = linkedInUrl;
        suppliedFields.add("linkedInUrl");
    }

    public List<Long> getSkillIds() {
        return skillIds;
    }

    public void setSkillIds(List<Long> skillIds) {
        this.skillIds = skillIds;
        suppliedFields.add("skillIds");
    }

    public boolean hasField(String field) {
        return suppliedFields.contains(field);
    }

}
