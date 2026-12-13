package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.DeveloperSummaryDTO;
import com.devconnect.DevConnect.dto.project.*;
import com.devconnect.DevConnect.model.*;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import static com.devconnect.DevConnect.service.Impl.RequestChecks.*;

@Service
@Transactional
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;

    public ProjectServiceImpl(ProjectRepository projectRepository, DeveloperRepository developerRepository) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getAllProjects() {
        return projectRepository.findAll(Sort.by("projectId")).stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectResponseDTO getProjectById(Long projectId) {
        return toResponse(findProject(projectId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsBySkill(String skill) {
        return projectRepository.findProjectsBySkill(requiredText(skill, "skill", 255))
                .stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId) {
        findDeveloper(developerId);
        return projectRepository.findProjectsByDeveloperId(developerId).stream().map(this::toResponse).toList();
    }

    @Override
    public ProjectResponseDTO addProject(CreateProjectRequestDTO request) {
        Project project = new Project();
        applyRequest(project, request, false);
        checkDuplicateTitle(project);
        return toResponse(projectRepository.saveAndFlush(project));
    }

    @Override
    public ProjectResponseDTO replaceProject(Long projectId, UpdateProjectRequestDTO request) {
        Project project = findProject(projectId);
        applyRequest(project, request, false);
        checkDuplicateTitle(project);
        return toResponse(projectRepository.saveAndFlush(project));
    }

    @Override
    public ProjectResponseDTO updateProject(Long projectId, PatchProjectRequestDTO request) {
        Project project = findProject(projectId);
        applyRequest(project, request, true);
        checkDuplicateTitle(project);
        return toResponse(projectRepository.saveAndFlush(project));
    }

    private Project findProject(Long id) {
        return projectRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Project " + id + " was not found"));
    }

    private Developer findDeveloper(Long id) {
        if (id == null || id <= 0) {
            throw badRequest("developer ID must be positive");
        }
        return developerRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Developer " + id + " was not found"));
    }

    private void applyRequest(Project project, ProjectRequestDTO request, boolean partial) {
        if (!partial || request.hasField("title")) {
            project.setTitle(requiredText(request.getTitle(), "title", 150));
        }
        if (!partial || request.hasField("description")) {
            project.setDescription(requiredText(request.getDescription(), "description", 4000));
        }
        if (!partial || request.hasField("status")) {
            if (request.getStatus() == null) {
                throw badRequest("status is required");
            }
            project.setStatus(request.getStatus());
        }
        if (!partial || request.hasField("ownerId")) {
            project.setOwner(findDeveloper(request.getOwnerId()));
        }
        if (!partial || request.hasField("members")) {
            replaceMembers(project, request.getMembers());
        }
        // A membership-only edit should also be visible in the project's update time.
        if (project.getProjectId() != null) {
            project.setUpdatedAt(LocalDateTime.now().truncatedTo(ChronoUnit.MICROS));
        }
    }

    private void replaceMembers(Project project, List<ProjectMemberRequestDTO> requests) {
        if (requests == null) {
            throw badRequest("members must be an array; use [] to remove all members");
        }
        Set<Long> ids = new HashSet<>();
        List<Developer> developers = new ArrayList<>();
        for (ProjectMemberRequestDTO request : requests) {
            if (request == null || request.getDeveloperId() == null || request.getMemberRole() == null) {
                throw badRequest("Each member needs a developerId and a non-null memberRole");
            }
            if (!ids.add(request.getDeveloperId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "A developer can be enrolled only once in a project");
            }
            developers.add(findDeveloper(request.getDeveloperId()));
        }

        project.getMembers().removeIf(member -> !ids.contains(member.getDeveloper().getDeveloperId()));
        for (int index = 0; index < requests.size(); index++) {
            ProjectMemberRequestDTO request = requests.get(index);
            ProjectMember member = project.getMembers().stream()
                    .filter(existing -> existing.getDeveloper().getDeveloperId().equals(request.getDeveloperId()))
                    .findFirst().orElse(null);
            if (member == null) {
                member = new ProjectMember();
                member.setProject(project);
                member.setDeveloper(developers.get(index));
                project.getMembers().add(member);
            }
            member.setMemberRole(request.getMemberRole());
        }
    }

    private void checkDuplicateTitle(Project project) {
        Long excludedId = project.getProjectId() == null ? 0L : project.getProjectId();
        if (projectRepository.existsByOwnerDeveloperIdAndTitleAndProjectIdNot(
                project.getOwner().getDeveloperId(), project.getTitle(), excludedId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This owner already has a project with the same title");
        }
    }

    private ProjectResponseDTO toResponse(Project project) {
        Developer owner = project.getOwner();
        List<ProjectMemberResponseDTO> members = project.getMembers().stream()
                .sorted(Comparator.comparing(member -> member.getDeveloper().getDeveloperId()))
                .map(member -> new ProjectMemberResponseDTO(member.getDeveloper().getDeveloperId(),
                        member.getDeveloper().getName(), member.getMemberRole(), member.getJoinedAt())).toList();
        return new ProjectResponseDTO(project.getProjectId(), project.getTitle(), project.getDescription(),
                project.getStatus(), new DeveloperSummaryDTO(owner.getDeveloperId(), owner.getName()),
                members, project.getCreatedAt(), project.getUpdatedAt());
    }
}
