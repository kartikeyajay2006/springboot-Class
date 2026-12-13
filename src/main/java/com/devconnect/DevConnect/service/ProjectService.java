package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.project.*;
import java.util.List;

public interface ProjectService {
    List<ProjectResponseDTO> getAllProjects();
    ProjectResponseDTO getProjectById(Long projectId);
    List<ProjectResponseDTO> getProjectsBySkill(String skill);
    List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId);
    ProjectResponseDTO addProject(CreateProjectRequestDTO request);
    ProjectResponseDTO replaceProject(Long projectId, UpdateProjectRequestDTO request);
    ProjectResponseDTO updateProject(Long projectId, PatchProjectRequestDTO request);
}
