package com.example.fleet.management.demo.auth.service;

import com.example.fleet.management.demo.auth.model.Role;
import com.example.fleet.management.demo.auth.model.User;
import com.example.fleet.management.demo.auth.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Controlled initial administrator bootstrap using environment configuration (no hardcoded secrets).
 */
@Component
public class AdminSeedRunner implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(AdminSeedRunner.class);

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final boolean enabled;
	private final String adminName;
	private final String adminEmail;
	private final String adminPassword;

	public AdminSeedRunner(
		UserRepository userRepository,
		PasswordEncoder passwordEncoder,
		@Value("${app.seed-admin.enabled:true}") boolean enabled,
		@Value("${app.seed-admin.name:System Administrator}") String adminName,
		@Value("${app.seed-admin.email:}") String adminEmail,
		@Value("${app.seed-admin.password:}") String adminPassword
	) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.enabled = enabled;
		this.adminName = adminName;
		this.adminEmail = adminEmail;
		this.adminPassword = adminPassword;
	}

	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		if (!enabled || userRepository.count() > 0) {
			return;
		}
		if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
			log.info("Skipping initial ADMIN seed because SEED_ADMIN_EMAIL or SEED_ADMIN_PASSWORD is not set.");
			return;
		}
		String normalizedEmail = User.normalizeEmail(adminEmail);
		String passwordHash = passwordEncoder.encode(adminPassword);
		userRepository.save(new User(adminName, normalizedEmail, passwordHash, Role.ADMIN, true));
		log.info("Seeded initial ADMIN account for {}", normalizedEmail);
	}
}
