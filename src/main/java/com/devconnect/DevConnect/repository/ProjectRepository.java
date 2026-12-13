package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    boolean existsByOwnerDeveloperIdAndTitleAndProjectIdNot(Long ownerId, String title, Long projectId);

    // A project's skills come from its owner and its enrolled developers.
    @Query("select distinct p from Project p left join p.owner.skills ownerSkill "
            + "left join p.members m left join m.developer.skills memberSkill "
            + "where lower(ownerSkill.name) = lower(:skill) "
            + "or lower(memberSkill.name) = lower(:skill) order by p.projectId")
    List<Project> findProjectsBySkill(@Param("skill") String skill);

    @Query("select distinct p from Project p left join p.members m "
            + "where p.owner.developerId = :developerId or m.developer.developerId = :developerId "
            + "order by p.projectId")
    List<Project> findProjectsByDeveloperId(@Param("developerId") Long developerId);
}
