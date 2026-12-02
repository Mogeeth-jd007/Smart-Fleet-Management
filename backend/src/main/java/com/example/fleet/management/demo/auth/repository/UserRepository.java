package com.example.fleet.management.demo.auth.repository;

import com.example.fleet.management.demo.auth.model.User;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence access for user accounts.
 */
public interface UserRepository extends JpaRepository<User, Long> {

	Optional<User> findByEmailIgnoreCase(String email);

	boolean existsByEmailIgnoreCase(String email);

	Page<User> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
