package com.zensos.backend.repository;

import com.zensos.backend.entity.SubscriptionDetails;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubscriptionDetailsRepository extends JpaRepository<SubscriptionDetails, Long> {

    Optional<SubscriptionDetails> findByCode(String code);

    List<SubscriptionDetails> findByActiveTrueOrderBySortOrderAsc();

    Optional<SubscriptionDetails> findFirstByNameAndActiveTrue(String name);

    Optional<SubscriptionDetails> findFirstByName(String name);
}
