package com.zensos.backend.repository;

import com.zensos.backend.entity.OrganizationSubscription;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizationSubscriptionRepository extends JpaRepository<OrganizationSubscription, Long> {

    Optional<OrganizationSubscription> findFirstByOrganizationIdOrderByStartedAtDescIdDesc(Long organizationId);
}
