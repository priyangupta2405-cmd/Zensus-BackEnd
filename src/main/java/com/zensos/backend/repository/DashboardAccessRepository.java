package com.zensos.backend.repository;

import com.zensos.backend.entity.DashboardAccess;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DashboardAccessRepository extends JpaRepository<DashboardAccess, Long> {

    List<DashboardAccess> findByUserIdOrderByGrantedAtDesc(Long userId);

    Optional<DashboardAccess> findByProjectIdAndUserId(Long projectId, Long userId);
}
