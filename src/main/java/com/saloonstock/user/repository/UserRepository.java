package com.saloonstock.user.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.saloonstock.user.entity.User;

public interface UserRepository extends JpaRepository<User, UUID> {

	Optional<User> getUserByUserId(UUID userId);
	Optional<User> findByEmail(String email);
}
