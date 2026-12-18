package com.zensos.backend.repository;

import com.zensos.backend.entity.ProjectMember;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectMemberRepository extends JpaRepository<ProjectMember, Long> {

    List<ProjectMember> findByUserIdAndStatus(Long userId, String status);

    Optional<ProjectMember> findByProjectIdAndUserId(Long projectId, Long userId);
}
