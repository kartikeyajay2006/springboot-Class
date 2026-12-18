package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.PageResponseDTO;
import com.devconnect.DevConnect.dto.developer.*;
import com.devconnect.DevConnect.service.DeveloperService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/developers")
public class DeveloperController {

    private final DeveloperService developerService;

    public DeveloperController(DeveloperService developerService) {
        this.developerService = developerService;
    }

    @GetMapping(params = {"!page", "!size", "!sort", "!order"})
    public List<DeveloperResponseDTO> getAllDevelopers() {
        return developerService.getAllDevelopers();
    }

    @GetMapping("/{id}")
    public DeveloperResponseDTO getDeveloperByID(@PathVariable("id") Long id) {
        return developerService.getDeveloperByID(id);
    }

    @GetMapping(value = "/search", params = {"!page", "!size", "!sort", "!order"})
    public List<DeveloperResponseDTO> getDevelopersBySkill(@RequestParam("skill") String skill) {
        return developerService.getDevelopersBySkill(skill);
    }

    // Explicit paging/sorting parameters opt into the instructor's page contract.
    @GetMapping
    public PageResponseDTO<DeveloperResponseDTO> getAllDevelopers(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "sort", defaultValue = "name") String sort,
            @RequestParam(name = "order", defaultValue = "asc") String order) {
        return developerService.getAllDevelopers(page, size, sort, order);
    }

    @GetMapping("/search")
    public PageResponseDTO<DeveloperResponseDTO> getDevelopersBySkill(
            @RequestParam("skill") String skill,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "sort", defaultValue = "name") String sort,
            @RequestParam(name = "order", defaultValue = "asc") String order) {
        return developerService.getDevelopersBySkill(skill, page, size, sort, order);
    }

    @PostMapping
    public ResponseEntity<DeveloperResponseDTO> addDeveloper(@Valid @RequestBody CreateDeveloperRequestDTO request) {
        DeveloperResponseDTO response = developerService.addDeveloper(request);
        return ResponseEntity.created(URI.create("/api/v1/developers/" + response.developerId())).body(response);
    }

    @PutMapping("/{id}")
    public DeveloperResponseDTO replaceDeveloper(@PathVariable("id") Long id,
                                                  @RequestBody UpdateDeveloperRequestDTO request) {
        return developerService.replaceDeveloper(id, request);
    }

    @PatchMapping("/{id}")
    public DeveloperResponseDTO updateDeveloper(@PathVariable("id") Long id,
                                                 @RequestBody PatchDeveloperRequestDTO request) {
        return developerService.updateDeveloper(id, request);
    }
}
