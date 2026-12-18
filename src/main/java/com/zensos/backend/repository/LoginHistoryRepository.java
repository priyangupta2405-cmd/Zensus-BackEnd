package com.zensos.backend.repository;

import com.zensos.backend.entity.LoginHistory;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoginHistoryRepository extends JpaRepository<LoginHistory, Long> {

    Optional<LoginHistory> findFirstByEmailIdAndLogoutTimeIsNullOrderByLoginTimeDescIdDesc(String emailId);
}
