package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.project.*;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    public List<ProjectResponseDTO> getAllProjects() {
        return projectService.getAllProjects();
    }

    @GetMapping("/{id}")
    public ProjectResponseDTO getProjectById(@PathVariable("id") Long id) {
        return projectService.getProjectById(id);
    }

    @GetMapping("/search")
    public List<ProjectResponseDTO> getProjectsBySkill(@RequestParam("skill") String skill) {
        return projectService.getProjectsBySkill(skill);
    }

    @GetMapping("/developer/{developerId}")
    public List<ProjectResponseDTO> getProjectsByDeveloperId(@PathVariable("developerId") Long developerId) {
        return projectService.getProjectsByDeveloperId(developerId);
    }

    @PostMapping
    public ResponseEntity<ProjectResponseDTO> addProject(@RequestBody CreateProjectRequestDTO request) {
        ProjectResponseDTO response = projectService.addProject(request);
        return ResponseEntity.created(URI.create("/api/v1/projects/" + response.projectId())).body(response);
    }

    @PutMapping("/{id}")
    public ProjectResponseDTO replaceProject(@PathVariable("id") Long id,
                                              @RequestBody UpdateProjectRequestDTO request) {
        return projectService.replaceProject(id, request);
    }

    @PatchMapping("/{id}")
    public ProjectResponseDTO updateProject(@PathVariable("id") Long id,
                                             @RequestBody PatchProjectRequestDTO request) {
        return projectService.updateProject(id, request);
    }
}
