package com.devconnect.DevConnect.controller;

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

    @GetMapping
    public List<DeveloperResponseDTO> getAllDevelopers() {
        return developerService.getAllDevelopers();
    }

    @GetMapping("/{id}")
    public DeveloperResponseDTO getDeveloperByID(@PathVariable("id") Long id) {
        return developerService.getDeveloperByID(id);
    }

    @GetMapping("/search")
    public List<DeveloperResponseDTO> getDevelopersBySkill(@RequestParam("skill") String skill) {
        return developerService.getDevelopersBySkill(skill);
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
