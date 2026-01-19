package com.saloonstock.user.service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.apache.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.saloonstock.user.dto.UserDto;
import com.saloonstock.user.entity.User;
import com.saloonstock.user.entity.VerificationToken;
import com.saloonstock.user.repository.UserRepository;
import com.saloonstock.user.repository.VerificationTokenRepository;

@Service
public class UserService {

	private final UserRepository userRepository;
	private final EmailService emailService;
	private final PasswordEncoder passwordEncoder;
	private final VerificationTokenRepository verificationTokenRepository;

	public UserService(UserRepository userRepository, EmailService emailService, PasswordEncoder passwordEncoder,
			VerificationTokenRepository verificationTokenRepository) {
		this.userRepository = userRepository;
		this.emailService = emailService;
		this.passwordEncoder = passwordEncoder;
		this.verificationTokenRepository = verificationTokenRepository;
	}

	public ResponseEntity<String> signUp(UserDto userDto) {
		// user.getRole -> OWNER then user should be linked to the saloon which is
		// another micro-service. by doing a rest call (Owner Id will be stored at
		// Saloon side)

		if (userDto.getEmail() == null || userDto.getPassword() == null) {
			return ResponseEntity.badRequest().body("email and password are required");
		}
		if (userRepository.findByEmail(userDto.getEmail()).isPresent()) {
			return ResponseEntity.status(HttpStatus.SC_CONFLICT).body("email already registered");
		}

		User user = new User();
		user.setUserId(UUID.randomUUID());
		user.setUserName(userDto.getUserName());
		user.setEmail(userDto.getEmail());
		user.setContactNumber(userDto.getContactNumber());
		user.setPasswordHash(passwordEncoder.encode(userDto.getPassword()));
		user.setActive(true);
		user.setEmailVerified(false);
		user.setCreatedAt(LocalDateTime.now());

		User.Address address = new User.Address();
		address.setStreet(userDto.getStreet());
		address.setCity(userDto.getCity());
		address.setState(userDto.getState());
		address.setPostalCode(userDto.getPostalCode());
		address.setCountry(userDto.getCountry());
		address.setLatitude(userDto.getLatitude());
		address.setLongitude(userDto.getLongitude());
		user.setAddress(address);

		// roles: convert incoming string to enum (guard against invalid roles)
		try {
			String roleFromFront = Optional.ofNullable(userDto.getUserRole()).orElse("USER").toUpperCase();
			User.UserRole roleEnum = User.UserRole.valueOf(roleFromFront);
			user.getRoles().add(roleEnum);
		} catch (IllegalArgumentException ex) {
			return ResponseEntity.badRequest().body("invalid role provided");
		}

		userRepository.save(user);
		emailService.sendEmailVerification(user);

		return ResponseEntity.ok("Signup successful. Please verify your email to login.");
	}

	public User getUser(UUID userId) {
		Optional<User> isAvailable = userRepository.getUserByUserId(userId);
		if (isAvailable.isEmpty()) {
			throw new IllegalArgumentException("User not found with user id " + userId);
		}
		return isAvailable.get();
	}

	public ResponseEntity<UserDto> getUserDetails(String email) {
		Optional<User> userDetails = userRepository.findByEmail(email);

		if (userDetails.isEmpty()) {
			throw new IllegalArgumentException("User not found");
		}

		User user = userDetails.get();

		UserDto userDto = new UserDto();
		userDto.setUserName(user.getUserName());
		userDto.setEmail(user.getEmail());
		userDto.setContactNumber(user.getContactNumber());

		// Address mapping
		if (user.getAddress() != null) {
			userDto.setStreet(user.getAddress().getStreet());
			userDto.setCity(user.getAddress().getCity());
			userDto.setState(user.getAddress().getState());
			userDto.setPostalCode(user.getAddress().getPostalCode());
			userDto.setCountry(user.getAddress().getCountry());

			// If latitude & longitude are stored inside address
			userDto.setLatitude(user.getAddress().getLatitude());
			userDto.setLongitude(user.getAddress().getLongitude());
		}

		// If the role is a Set<UserRole>, choose the primary role or return first
		if (user.getRoles() != null && !user.getRoles().isEmpty()) {
			userDto.setUserRole(user.getRoles().stream().findFirst().get().name());
		}

		return ResponseEntity.ok(userDto);
	}

	public ResponseEntity<UserDto> updateUser(String email, UserDto updateDto) {

		User user = userRepository.findByEmail(email).orElseThrow(() -> new IllegalArgumentException("User not found"));

		if (updateDto.getUserName() != null && !updateDto.getUserName().isBlank()) {
			user.setUserName(updateDto.getUserName());
		}

		if (updateDto.getContactNumber() != null && !updateDto.getContactNumber().isBlank()) {
			user.setContactNumber(updateDto.getContactNumber());
		}

		// Update role if needed (optional)
		if (updateDto.getUserRole() != null && !updateDto.getUserRole().isBlank()) {
			try {
				User.UserRole role = User.UserRole.valueOf(updateDto.getUserRole().toUpperCase());
				user.getRoles().clear(); // if you allow only one role
				user.getRoles().add(role);
			} catch (IllegalArgumentException e) {
				throw new IllegalArgumentException("Invalid role provided");
			}
		}

		if (user.getAddress() == null) {
			user.setAddress(new User.Address());
		}

		User.Address address = user.getAddress();

		if (updateDto.getStreet() != null)
			address.setStreet(updateDto.getStreet());
		if (updateDto.getCity() != null)
			address.setCity(updateDto.getCity());
		if (updateDto.getState() != null)
			address.setState(updateDto.getState());
		if (updateDto.getPostalCode() != null)
			address.setPostalCode(updateDto.getPostalCode());
		if (updateDto.getCountry() != null)
			address.setCountry(updateDto.getCountry());
		if (updateDto.getLatitude() != null)
			address.setLatitude(updateDto.getLatitude());
		if (updateDto.getLongitude() != null)
			address.setLongitude(updateDto.getLongitude());

		userRepository.save(user);

		// 4. Prepare updated DTO for response
		UserDto response = new UserDto();
		response.setUserName(user.getUserName());
		response.setEmail(user.getEmail());
		response.setContactNumber(user.getContactNumber());
		response.setUserRole(user.getRoles().stream().findFirst().get().name());

		response.setStreet(address.getStreet());
		response.setCity(address.getCity());
		response.setState(address.getState());
		response.setPostalCode(address.getPostalCode());
		response.setCountry(address.getCountry());
		response.setLatitude(address.getLatitude());
		response.setLongitude(address.getLongitude());

		return ResponseEntity.ok(response);
	}

	public ResponseEntity<String> deleteUser(String email) {
		User user = userRepository.findByEmail(email).orElseThrow(() -> new IllegalArgumentException("User not found"));

		// delete token
		verificationTokenRepository.deleteByUser(user);

		// delete user
		userRepository.delete(user);
		return ResponseEntity.ok("User Deleted");
	}

	public ResponseEntity<?> changePassword(String email, UserDto userDto) {
		User user = userRepository.findByEmail(email).orElseThrow(() -> new IllegalArgumentException("User not found"));
		if (!passwordEncoder.matches(userDto.getOldPassword(), user.getPasswordHash())) {
			return ResponseEntity.badRequest().body(Map.of("Invalid Credentials", "Old password is incorrect"));
		}
		user.setPasswordHash(passwordEncoder.encode(userDto.getNewPassword()));
		userRepository.save(user);

		return ResponseEntity.ok(Map.of("Successful", "Password changed successfully"));
	}

	public ResponseEntity<?> forgotPassword(String email) {
		User user = userRepository.findByEmail(email).orElseThrow(() -> new IllegalArgumentException("User not found"));
		return emailService.sendPasswordReset(user);
	}

	public ResponseEntity<?> resetPassword(String token, UserDto userDto) {
		Optional<VerificationToken> tokenData = verificationTokenRepository.findByToken(token);
		if(tokenData.isEmpty()) {
			return ResponseEntity.badRequest().body(Map.of("Invalid Token", "Please Check your credentials"));
		}
		VerificationToken tok = tokenData.get();
		if(tok.getExpireyDate().isBefore(LocalDateTime.now())) {
			return ResponseEntity.badRequest().body(Map.of("Invalid Token", "Token Expired please try again"));
		}
		User user = tok.getUser();
		
		if(!userDto.getNewPassword().equals(userDto.getConfirmPassword())) {
			return ResponseEntity.badRequest().body(Map.of("Password Mismatch", "Please check the password and confirm password."));
		}
		
		user.setPasswordHash(passwordEncoder.encode(userDto.getNewPassword()));
		userRepository.save(user);
		verificationTokenRepository.delete(tok);
		return ResponseEntity.ok(Map.of("Successful", "Password Reset Successful"));
	}
}
