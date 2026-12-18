package com.zensos.backend.repository;

import com.zensos.backend.entity.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailId(String emailId);

    boolean existsByEmailId(String emailId);
}
