package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.*;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import static com.devconnect.DevConnect.service.Impl.RequestChecks.*;

@Service
@Transactional
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillRepository skillRepository;

    public DeveloperServiceImpl(DeveloperRepository developerRepository, SkillRepository skillRepository) {
        this.developerRepository = developerRepository;
        this.skillRepository = skillRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getAllDevelopers() {
        return developerRepository.findAll(Sort.by("developerId")).stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DeveloperResponseDTO getDeveloperByID(Long developerId) {
        return toResponse(findDeveloper(developerId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getDevelopersBySkill(String skill) {
        String name = requiredText(skill, "skill", 255);
        return developerRepository.findDevelopersBySkill(name).stream().map(this::toResponse).toList();
    }

    @Override
    public DeveloperResponseDTO addDeveloper(CreateDeveloperRequestDTO request) {
        Developer developer = new Developer();
        applyRequest(developer, request, false);
        checkDuplicates(developer);
        return toResponse(developerRepository.saveAndFlush(developer));
    }

    @Override
    public DeveloperResponseDTO replaceDeveloper(Long developerId, UpdateDeveloperRequestDTO request) {
        Developer developer = findDeveloper(developerId);
        applyRequest(developer, request, false);
        checkDuplicates(developer);
        return toResponse(developerRepository.saveAndFlush(developer));
    }

    @Override
    public DeveloperResponseDTO updateDeveloper(Long developerId, PatchDeveloperRequestDTO request) {
        Developer developer = findDeveloper(developerId);
        applyRequest(developer, request, true);
        checkDuplicates(developer);
        return toResponse(developerRepository.saveAndFlush(developer));
    }

    private Developer findDeveloper(Long id) {
        return developerRepository.findById(id).orElseThrow(() ->
                new ResourceNotFoundException("Developer", "developerId", id));
    }

    private void applyRequest(Developer developer, DeveloperRequestDTO request, boolean partial) {
        if (!partial || request.hasField("name")) {
            developer.setName(requiredText(request.getName(), "name", 100));
        }
        if (!partial || request.hasField("email")) {
            String email = requiredText(request.getEmail(), "email", 255).toLowerCase(Locale.ROOT);
            if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
                throw badRequest("email must be a valid email address");
            }
            developer.setEmail(email);
        }
        if (!partial || request.hasField("phoneNumber")) {
            developer.setPhoneNumber(requiredText(request.getPhoneNumber(), "phoneNumber", 30));
        }
        if (!partial || request.hasField("bio")) {
            developer.setBio(requiredText(request.getBio(), "bio", 2000));
        }
        if (!partial || request.hasField("city")) {
            developer.setCity(optionalText(request.getCity(), "city", 255));
        }
        if (!partial || request.hasField("gitHubUrl")) {
            developer.setGithubInURL(optionalText(request.getGitHubUrl(), "gitHubUrl", 255));
        }
        if (!partial || request.hasField("linkedInUrl")) {
            developer.setLinkedInURL(optionalText(request.getLinkedInUrl(), "linkedInUrl", 255));
        }
        if (!partial || request.hasField("yearsOfExperience")) {
            Double years = request.getYearsOfExperience();
            if (years != null && (!Double.isFinite(years) || years < 0 || years > 60)) {
                throw badRequest("yearsOfExperience must be between 0 and 60");
            }
            developer.setYearsOfExperience(years);
        }
        if (!partial || request.hasField("skillIds")) {
            developer.setSkills(resolveSkills(request.getSkillIds()));
        }
        if (developer.getDeveloperId() != null) {
            developer.setUpdatedAt(LocalDateTime.now().truncatedTo(ChronoUnit.MICROS));
        }
    }

    private List<Skill> resolveSkills(List<Long> ids) {
        if (ids == null || ids.stream().anyMatch(id -> id == null || id <= 0)) {
            throw badRequest("skillIds must be an array of positive IDs; use [] to clear skills");
        }
        if (new HashSet<>(ids).size() != ids.size()) {
            throw badRequest("skillIds must not contain duplicates");
        }
        List<Skill> skills = new ArrayList<>();
        for (Long id : ids) {
            skills.add(skillRepository.findById(id).orElseThrow(() ->
                    new ResourceNotFoundException("Skill", "skillId", id)));
        }
        return skills;
    }

    private void checkDuplicates(Developer developer) {
        Long excludedId = developer.getDeveloperId() == null ? 0L : developer.getDeveloperId();
        if (developerRepository.existsByEmailIgnoreCaseAndDeveloperIdNot(developer.getEmail(), excludedId)) {
            throw new DuplicateResourceException("Developer", "email", developer.getEmail());
        }
        if (developerRepository.existsByPhoneNumberAndDeveloperIdNot(developer.getPhoneNumber(), excludedId)) {
            throw new DuplicateResourceException("Developer", "phoneNumber", developer.getPhoneNumber());
        }
        if (developer.getLinkedInURL() != null && developerRepository
                .existsByLinkedInURLAndDeveloperIdNot(developer.getLinkedInURL(), excludedId)) {
            throw new DuplicateResourceException("Developer", "linkedInUrl", developer.getLinkedInURL());
        }
        if (developer.getGithubInURL() != null && developerRepository
                .existsByGithubInURLAndDeveloperIdNot(developer.getGithubInURL(), excludedId)) {
            throw new DuplicateResourceException("Developer", "gitHubUrl", developer.getGithubInURL());
        }
    }

    private DeveloperResponseDTO toResponse(Developer developer) {
        List<SkillResponseDTO> skills = developer.getSkills().stream()
                .sorted(Comparator.comparing(Skill::getSkillId))
                .map(skill -> new SkillResponseDTO(skill.getSkillId(), skill.getName(), skill.getCategory())).toList();
        return new DeveloperResponseDTO(developer.getDeveloperId(), developer.getName(), developer.getEmail(),
                developer.getPhoneNumber(), developer.getBio(), developer.getCity(), developer.getYearsOfExperience(),
                developer.getGithubInURL(), developer.getLinkedInURL(), skills,
                developer.getCreatedAt(), developer.getUpdatedAt());
    }
}
