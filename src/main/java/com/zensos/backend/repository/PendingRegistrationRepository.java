package com.zensos.backend.repository;

import com.zensos.backend.entity.PendingRegistration;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PendingRegistrationRepository extends JpaRepository<PendingRegistration, Long> {

    Optional<PendingRegistration> findByEmailId(String emailId);

    void deleteByEmailId(String emailId);
}
