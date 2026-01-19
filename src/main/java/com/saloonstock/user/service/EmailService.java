package com.saloonstock.user.service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import com.saloonstock.user.entity.User;
import com.saloonstock.user.entity.VerificationToken;
import com.saloonstock.user.repository.UserRepository;
import com.saloonstock.user.repository.VerificationTokenRepository;

@Service
public class EmailService {

	private JavaMailSender mailSender;
	private VerificationTokenRepository tokenRepository;
	private UserRepository userRepository;

	public EmailService(JavaMailSender mailSender, VerificationTokenRepository tokenRepository,
			UserRepository userRepository) {
		this.mailSender = mailSender;
		this.tokenRepository = tokenRepository;
		this.userRepository = userRepository;
	}

	public ResponseEntity<String> sendEmailVerification(User user) {
		Optional<VerificationToken> oldToken = tokenRepository.findByUser(user);

		VerificationToken verificationToken;

		if (oldToken.isEmpty()) {
			verificationToken = new VerificationToken();
			verificationToken.setUser(user);
		} else {
			verificationToken = oldToken.get();
		}
		String token = UUID.randomUUID().toString();
		LocalDateTime expirey = LocalDateTime.now().plusMinutes(15);
		verificationToken.setToken(token);
		verificationToken.setExpireyDate(expirey);
		tokenRepository.save(verificationToken);

		String link = "http://localhost:1002/api/user/public/verify?token=" + token;
		String body = "Click the link to verify your email (expires in 15 minutes):\n" + link;
		sendVerificationEmail(user.getEmail(), body, "Verify your email");
		return ResponseEntity.ok("Verification email sent.");
	}

	public ResponseEntity<String> resendEmailVerification(String email) {
		User user = userRepository.findByEmail(email).orElseThrow(() -> new IllegalArgumentException("User not found"));

		if (user.isEmailVerified()) {
			throw new IllegalArgumentException("Email already verified.");
		}

		return sendEmailVerification(user);
	}

	public void sendVerificationEmail(String toEmail, String body, String subject) {
		SimpleMailMessage smp = new SimpleMailMessage();
		smp.setFrom("pasupularevanth45@gmail.com");
		smp.setTo(toEmail);
		smp.setSubject(subject);
		smp.setText(body);

		mailSender.send(smp);
	}

	public ResponseEntity<String> verifyEmail(String token) {
		VerificationToken verificationToken = tokenRepository.findByToken(token)
				.orElseThrow(() -> new RuntimeException("Invalid Token"));

		if (verificationToken.getExpireyDate().isBefore(LocalDateTime.now())) {
			return ResponseEntity.badRequest().body("Token Expired");
		}

		User user = verificationToken.getUser();
		user.setEmailVerified(true);
		userRepository.save(user);

		return ResponseEntity.ok("Email Verifed");
	}

	public ResponseEntity<?> sendPasswordReset(User user) {
		Optional<VerificationToken> oldToken = tokenRepository.findByUser(user);

		VerificationToken verificationToken;

		if (oldToken.isEmpty()) {
			verificationToken = new VerificationToken();
			verificationToken.setUser(user);
		} else {
			verificationToken = oldToken.get();
		}
		
		String token = UUID.randomUUID().toString();
		LocalDateTime expirey = LocalDateTime.now().plusMinutes(15);
		verificationToken.setToken(token);
		verificationToken.setExpireyDate(expirey);
		tokenRepository.save(verificationToken);
		
		String link = "http://localhost:1002/api/user/public/resetPassword?token=" + token;
		String body = "Click the link to reset your password (expires in 15 minutes):\n" + link;
		sendVerificationEmail(user.getEmail(), body, "Password Reset");
		return ResponseEntity.ok(Map.of("Successful", "Reset Mail sent successful"));
	}

}
