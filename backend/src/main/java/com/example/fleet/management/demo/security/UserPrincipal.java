package com.example.fleet.management.demo.security;

import com.example.fleet.management.demo.auth.model.Role;
import com.example.fleet.management.demo.auth.model.User;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * Authenticated user principal stored in the Spring Security context.
 */
public class UserPrincipal implements UserDetails {

	private final Long id;
	private final String name;
	private final String email;
	private final String passwordHash;
	private final Role role;
	private final boolean active;

	public UserPrincipal(User user) {
		this.id = user.getId();
		this.name = user.getName();
		this.email = user.getEmail();
		this.passwordHash = user.getPasswordHash();
		this.role = user.getRole();
		this.active = user.isActive();
	}

	public UserPrincipal(Long id, String name, String email, String passwordHash, Role role, boolean active) {
		this.id = id;
		this.name = name;
		this.email = email;
		this.passwordHash = passwordHash;
		this.role = role;
		this.active = active;
	}

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public String getEmail() {
		return email;
	}

	public Role getRole() {
		return role;
	}

	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
	}

	@Override
	public String getPassword() {
		return passwordHash;
	}

	@Override
	public String getUsername() {
		return email;
	}

	@Override
	public boolean isEnabled() {
		return active;
	}
}
