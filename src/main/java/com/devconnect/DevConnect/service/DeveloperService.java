package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.model.Developer;

import java.util.List;

public interface DeveloperService {

    /*
    Returns all the developers present in the Developer Store
     */
    public List<Developer> getAllDevelopers();

    public Developer getDeveloperByID(Long developerId);

    public List<Developer> getDevelopersBySkill(String skill);

    public Developer addDeveloper(Developer newDeveloper);

    public Developer replaceDeveloper(Long developerId, Developer newDeveloper);

}
