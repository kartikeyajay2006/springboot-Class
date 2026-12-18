package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Developer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface DeveloperRepository extends JpaRepository<Developer, Long> {

    boolean existsByEmail(String email);
    boolean existsByPhoneNumber(String phoneNumber);

    boolean existsByEmailIgnoreCaseAndDeveloperIdNot(String email, Long developerId);
    boolean existsByPhoneNumberAndDeveloperIdNot(String phoneNumber, Long developerId);
    boolean existsByLinkedInURLAndDeveloperIdNot(String linkedInURL, Long developerId);
    boolean existsByGithubInURLAndDeveloperIdNot(String githubInURL, Long developerId);

    @Query("select distinct d from Developer d join d.skills s "
            + "where lower(s.name) = lower(:skill) order by d.developerId")
    List<Developer> findDevelopersBySkill(@Param("skill") String skill);

    @Query(value = "select distinct d from Developer d join d.skills s where lower(s.name) = lower(:skill)",
            countQuery = "select count(distinct d) from Developer d join d.skills s where lower(s.name) = lower(:skill)")
    Page<Developer> findDevelopersBySkill(@Param("skill") String skill, Pageable pageable);
}
