package com.zensos.backend.repository;

import com.zensos.backend.entity.OrganizationInvite;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizationInviteRepository extends JpaRepository<OrganizationInvite, Long> {

    Optional<OrganizationInvite> findFirstByEmailAndStatusOrderByCreatedAtDescIdDesc(String email, String status);

    Optional<OrganizationInvite> findFirstByOrganizationIdAndEmailAndStatusOrderByCreatedAtDescIdDesc(
            Long organizationId, String email, String status);
}
