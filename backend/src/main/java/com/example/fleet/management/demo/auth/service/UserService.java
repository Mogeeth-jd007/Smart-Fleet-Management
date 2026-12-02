package com.example.fleet.management.demo.auth.service;

import com.example.fleet.management.demo.auth.dto.CreateUserRequest;
import com.example.fleet.management.demo.auth.dto.UserSummaryResponse;
import com.example.fleet.management.demo.auth.model.User;
import com.example.fleet.management.demo.auth.repository.UserRepository;
import com.example.fleet.management.demo.common.exception.BusinessValidationException;
import com.example.fleet.management.demo.common.exception.ConflictException;
import com.example.fleet.management.demo.common.exception.ResourceNotFoundException;
import com.example.fleet.management.demo.common.response.PagedResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business logic for ADMIN user management.
 */
@Service
public class UserService {

	private static final int MAX_PAGE_SIZE = 100;

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;

	public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Transactional(readOnly = true)
	public PagedResponse<UserSummaryResponse> listUsers(int page, int size) {
		if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
			throw new BusinessValidationException("Page must be >= 0 and size must be between 1 and 100");
		}
		Page<UserSummaryResponse> result = userRepository
			.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size))
			.map(UserSummaryResponse::from);
		return PagedResponse.from(result);
	}

	@Transactional
	public UserSummaryResponse createUser(CreateUserRequest request) {
		String normalizedEmail = User.normalizeEmail(request.email());
		if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
			throw new ConflictException("A user with this email already exists");
		}
		String passwordHash = passwordEncoder.encode(request.password());
		User user = new User(request.name(), normalizedEmail, passwordHash, request.role(), true);
		User saved = userRepository.save(user);
		return UserSummaryResponse.from(saved);
	}

	@Transactional
	public UserSummaryResponse deactivateUser(Long userId, Long actingAdminId) {
		if (userId.equals(actingAdminId)) {
			throw new BusinessValidationException("An administrator cannot deactivate their own account");
		}
		User user = userRepository.findById(userId)
			.orElseThrow(() -> new ResourceNotFoundException("User not found"));
		user.deactivate();
		User saved = userRepository.save(user);
		return UserSummaryResponse.from(saved);
	}
}
