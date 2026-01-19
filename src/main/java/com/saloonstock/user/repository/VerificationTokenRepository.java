package com.saloonstock.user.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.saloonstock.user.entity.User;
import com.saloonstock.user.entity.VerificationToken;

public interface VerificationTokenRepository extends JpaRepository<VerificationToken, Long>{
	Optional<VerificationToken> findByToken(String token);
	Optional<VerificationToken> findByUser(User user);
	void deleteByUser(User user);
}
