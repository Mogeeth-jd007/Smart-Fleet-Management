package com.example.fleet.management.demo.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.fleet.management.demo.auth.dto.CreateUserRequest;
import com.example.fleet.management.demo.auth.dto.UserSummaryResponse;
import com.example.fleet.management.demo.auth.model.Role;
import com.example.fleet.management.demo.auth.model.User;
import com.example.fleet.management.demo.auth.repository.UserRepository;
import com.example.fleet.management.demo.auth.service.UserService;
import com.example.fleet.management.demo.common.exception.BusinessValidationException;
import com.example.fleet.management.demo.common.exception.ConflictException;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class UserServiceTest {

	@Test
	void createUserHashesPasswordAndNormalizesEmail() {
		UserRepository repository = mock(UserRepository.class);
		PasswordEncoder encoder = new BCryptPasswordEncoder();
		UserService service = new UserService(repository, encoder);

		when(repository.existsByEmailIgnoreCase("fleet@example.com")).thenReturn(false);
		when(repository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

		UserSummaryResponse response = service.createUser(
			new CreateUserRequest("Fleet Lead", "  Fleet@Example.COM ", "StrongPass123", Role.FLEET_MANAGER)
		);

		ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
		verify(repository).save(captor.capture());
		User saved = captor.getValue();

		assertEquals("fleet@example.com", saved.getEmail());
		assertNotEquals("StrongPass123", saved.getPasswordHash());
		assertTrue(encoder.matches("StrongPass123", saved.getPasswordHash()));
		assertTrue(response.active());
	}

	@Test
	void createUserRejectsDuplicateEmail() {
		UserRepository repository = mock(UserRepository.class);
		UserService service = new UserService(repository, new BCryptPasswordEncoder());
		when(repository.existsByEmailIgnoreCase("dup@example.com")).thenReturn(true);

		assertThrows(ConflictException.class, () -> service.createUser(
			new CreateUserRequest("Dup", "dup@example.com", "StrongPass123", Role.FLEET_MANAGER)
		));
	}

	@Test
	void deactivateUserRejectsSelfDeactivation() {
		UserRepository repository = mock(UserRepository.class);
		UserService service = new UserService(repository, new BCryptPasswordEncoder());

		assertThrows(BusinessValidationException.class, () -> service.deactivateUser(1L, 1L));
	}

	@Test
	void deactivateUserMarksTargetInactive() {
		UserRepository repository = mock(UserRepository.class);
		UserService service = new UserService(repository, new BCryptPasswordEncoder());
		User target = new User("Manager", "mgr@example.com", "hash", Role.FLEET_MANAGER, true);

		when(repository.findById(2L)).thenReturn(Optional.of(target));
		when(repository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

		UserSummaryResponse response = service.deactivateUser(2L, 1L);
		assertFalse(response.active());
	}
}
