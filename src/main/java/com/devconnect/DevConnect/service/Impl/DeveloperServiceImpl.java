package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;

    DeveloperServiceImpl(DeveloperRepository developerRepository) {
        this.developerRepository = developerRepository;
    }

    // In Memory Storage
    // ConcurrentHashMap - Thread safe hashmap - safe for concurrent requests.
    private final Map<Long, Developer> developerStore = new ConcurrentHashMap<>();
    private final AtomicLong idCounter = new AtomicLong(1);


    @Override
    public List<Developer> getAllDevelopers() {

        return new ArrayList<>(developerStore.values());

    }

    @Override
    public Developer getDeveloperByID(Long developerId) {
        if(!developerStore.containsKey(developerId)) {
            return null;
        }

        return developerStore.get(developerId);

    }

    @Override
    public List<Developer> getDevelopersBySkill(String skill) {
        List<Developer> developersWithSkill = new ArrayList<>();

        for(Developer developer : developerStore.values()) {
            if (developer.getSkills().contains(skill)) {
                developersWithSkill.add(developer);
            }
        }

        return developersWithSkill;
    }

    @Override
    public Developer addDeveloper(Developer newDeveloper) {
        //Duplicate Check
        for(Developer existingDeveloper : developerStore.values()) {
            if (existingDeveloper.getEmail().equals(newDeveloper.getEmail()) ||
                    existingDeveloper.getPhoneNumber().equals(newDeveloper.getPhoneNumber())) {
                return null;
            }
        }

        newDeveloper.setDeveloperId(idCounter.getAndIncrement());
        if(newDeveloper.getDeveloperId() > 3) {
            newDeveloper.addSkill("React");
            newDeveloper.addSkill("Java");
        }
        newDeveloper.addSkill("JavaScript");
        newDeveloper.addSkill("Python");
        newDeveloper.addSkill("Numpy");

        developerStore.put(newDeveloper.getDeveloperId(), newDeveloper);
        return newDeveloper;
    }

    @Override
    public Developer replaceDeveloper(Long developerId, Developer newDeveloper) {

        if(!developerStore.containsKey(developerId)) {
            return null;
        }

        developerStore.remove(developerId);
        newDeveloper.setDeveloperId(developerId);
        developerStore.put(developerId, newDeveloper);

        return newDeveloper;

    }

    @Override
    public Developer updateDeveloper(Long developerId, Map<String, Object> updatedValues) {
        return null;
    }
}
