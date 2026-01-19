package com.saloonstock.user.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.saloonstock.user.dto.LoginRequest;
import com.saloonstock.user.entity.User;
import com.saloonstock.user.repository.UserRepository;
import com.saloonstock.user.security.AppUserDetailsService;
import com.saloonstock.user.security.JwtUtil;

@RestController
@RequestMapping("/auth")
public class AuthController {

	private final AuthenticationManager authenticationManager;
	private final JwtUtil jwtUtil;
	private final AppUserDetailsService userDetailsService;
	private final UserRepository userRepository;

	public AuthController(AuthenticationManager authenticationManager, JwtUtil jwtUtil,
			AppUserDetailsService userDetailsService, UserRepository userRepository) {
		this.authenticationManager = authenticationManager;
		this.jwtUtil = jwtUtil;
		this.userDetailsService = userDetailsService;
		this.userRepository = userRepository;
	}

	@PostMapping("/login")
	public ResponseEntity<?> login(@RequestBody LoginRequest req) {
		User user = userRepository.findByEmail(req.getEmail())
				.orElseThrow(() -> new IllegalArgumentException("Please check the credentials and try again"));

		if (!user.isEmailVerified()) {
			String resendUrl = "http://localhost:1002/api/user/resendVerification?email=" + req.getEmail();
			return ResponseEntity.badRequest().body(Map.of("error", "EMAIL_NOT_VERIFIED", "message",
					"Please verify your email before logging in.", "resendUrl", resendUrl));
		}

		try {
			Authentication authentication = authenticationManager
					.authenticate(new UsernamePasswordAuthenticationToken(req.getEmail(), req.getPassword()));
			SecurityContextHolder.getContext().setAuthentication(authentication);

			UserDetails userDetails = (UserDetails) authentication.getPrincipal();
			String token = jwtUtil.generateToken(userDetails);

			Map<String, String> responseBody = Map.of("token", token, "message", "login successful");
			return ResponseEntity.ok(responseBody);
		} catch (Exception ex) {
			return ResponseEntity.badRequest()
					.body(Map.of("error", "INVALID_CREDENTIALS", "message", "Email or password incorrect"));
		}

	}

}
