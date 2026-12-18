package com.zensos.backend.repository;

import com.zensos.backend.entity.OrganizationUser;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizationUserRepository extends JpaRepository<OrganizationUser, Long> {

    List<OrganizationUser> findByUserIdAndStatusOrderByJoinedAtAsc(Long userId, String status);

    List<OrganizationUser> findByOrganizationIdAndStatusOrderByJoinedAtAsc(Long organizationId, String status);

    Optional<OrganizationUser> findByOrganizationIdAndUserId(Long organizationId, Long userId);

    long countByOrganizationIdAndStatus(Long organizationId, String status);
}
