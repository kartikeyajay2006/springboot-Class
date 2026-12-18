package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.PageResponseDTO;
import com.devconnect.DevConnect.dto.developer.*;
import java.util.List;

public interface DeveloperService {
    List<DeveloperResponseDTO> getAllDevelopers();
    PageResponseDTO<DeveloperResponseDTO> getAllDevelopers(int page, int size, String sort, String order);
    DeveloperResponseDTO getDeveloperByID(Long developerId);
    List<DeveloperResponseDTO> getDevelopersBySkill(String skill);
    PageResponseDTO<DeveloperResponseDTO> getDevelopersBySkill(String skill, int page, int size, String sort, String order);
    DeveloperResponseDTO addDeveloper(CreateDeveloperRequestDTO request);
    DeveloperResponseDTO replaceDeveloper(Long developerId, UpdateDeveloperRequestDTO request);
    DeveloperResponseDTO updateDeveloper(Long developerId, PatchDeveloperRequestDTO request);
}
