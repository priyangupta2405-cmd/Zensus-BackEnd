package com.zensos.backend.repository;

import com.zensos.backend.entity.Project;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    List<Project> findByOrganizationIdAndStatusOrderByCreatedAtDesc(Long organizationId, String status);
}
