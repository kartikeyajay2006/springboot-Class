package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.PageResponseDTO;
import com.devconnect.DevConnect.dto.developer.*;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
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
import java.util.Set;
import static com.devconnect.DevConnect.service.Impl.RequestChecks.*;

@Service
@Transactional
public class DeveloperServiceImpl implements DeveloperService {

    private static final int MAX_SIZE = 100;
    private static final int DEFAULT_SIZE = 20;
    private static final Set<String> SORT_FIELDS = Set.of("developerId", "name", "email", "phoneNumber",
            "city", "yearsOfExperience", "createdAt", "updatedAt");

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
    @Transactional(readOnly = true)
    public PageResponseDTO<DeveloperResponseDTO> getAllDevelopers(int page, int size, String sort, String order) {
        Pageable pageable = pagination(page, size, sort, order);
        return PageResponseDTO.of(developerRepository.findAll(pageable).map(this::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponseDTO<DeveloperResponseDTO> getDevelopersBySkill(
            String skill, int page, int size, String sort, String order) {
        String name = requiredText(skill, "skill", 255);
        Pageable pageable = pagination(page, size, sort, order);
        return PageResponseDTO.of(developerRepository.findDevelopersBySkill(name, pageable).map(this::toResponse));
    }

    private Pageable pagination(int page, int size, String sort, String order) {
        if (page < 0) {
            throw badRequest("page must be zero or greater");
        }
        int pageSize = size < 1 ? DEFAULT_SIZE : Math.min(size, MAX_SIZE);
        String property = requiredText(sort, "sort", 80);
        if (!SORT_FIELDS.contains(property)) {
            throw badRequest("Unsupported developer sort field");
        }
        String direction = requiredText(order, "order", 4).toLowerCase(Locale.ROOT);
        if (!direction.equals("asc") && !direction.equals("desc")) {
            throw badRequest("order must be asc or desc");
        }
        Sort sorted = Sort.by(direction.equals("asc") ? Sort.Direction.ASC : Sort.Direction.DESC, property);
        if (!property.equals("developerId")) {
            sorted = sorted.and(Sort.by("developerId"));
        }
        return PageRequest.of(page, pageSize, sorted);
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
