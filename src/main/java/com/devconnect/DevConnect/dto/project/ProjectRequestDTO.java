package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.ProjectStatus;
import java.util.ArrayList;
import java.util.List;

public class ProjectRequestDTO {
    private final java.util.Set<String> suppliedFields = new java.util.HashSet<>();

    private String title;

    private String description;

    private ProjectStatus status;

    private Long ownerId;

    private List<ProjectMemberRequestDTO> members = new ArrayList<>();

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
        suppliedFields.add("title");
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
        suppliedFields.add("description");
    }

    public ProjectStatus getStatus() {
        return status;
    }

    public void setStatus(ProjectStatus status) {
        this.status = status;
        suppliedFields.add("status");
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        suppliedFields.add("ownerId");
    }

    public List<ProjectMemberRequestDTO> getMembers() {
        return members;
    }

    public void setMembers(List<ProjectMemberRequestDTO> members) {
        this.members = members;
        suppliedFields.add("members");
    }

    public boolean hasField(String field) {
        return suppliedFields.contains(field);
    }

}
