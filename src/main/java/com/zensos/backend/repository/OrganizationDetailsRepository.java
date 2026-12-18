package com.zensos.backend.repository;

import com.zensos.backend.entity.OrganizationDetails;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizationDetailsRepository extends JpaRepository<OrganizationDetails, Long> {

    Optional<OrganizationDetails> findByUser_Id(Long userId);
}
