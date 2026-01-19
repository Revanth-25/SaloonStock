package com.saloonstock.user.controller;

import java.security.Principal;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.saloonstock.user.dto.UserDto;
import com.saloonstock.user.service.EmailService;
import com.saloonstock.user.service.UserService;

@RestController
@RequestMapping("/api/user")
public class UserController {

	private UserService userService;
	private EmailService emailService;

	public UserController(UserService userService, EmailService emailService) {
		this.userService = userService;
		this.emailService = emailService;
	}

	@PostMapping("/public/signUp")
	public ResponseEntity<String> registerUser(@RequestBody UserDto user) {
		return userService.signUp(user);
	}

	@GetMapping("/profile")
	public ResponseEntity<UserDto> profile(Principal principal) {
		String email = principal.getName();
		return userService.getUserDetails(email);
	}

	@GetMapping("/public/verify")
	public ResponseEntity<String> verifyEmail(@RequestParam String token) {
		return emailService.verifyEmail(token);
	}

	@GetMapping("/public/resendVerification")
	public ResponseEntity<String> resendVerification(@RequestParam String email) {
		return emailService.resendEmailVerification(email);
	}

	@PutMapping("/update")
	public ResponseEntity<UserDto> updateUser(Principal principal, @RequestBody UserDto userDto) {
		String email = principal.getName();
		return userService.updateUser(email, userDto);
	}

	@DeleteMapping("/delete")
	public ResponseEntity<String> deleteUser(Principal principal){
		String email = principal.getName();
		return userService.deleteUser(email);
	}
	
	//Login Security
	//incrementFailedLoginAttempts(email)
	//lockAccount(email)
	//resetFailedLoginAttempts(email)
	
	//Password Management
	//changePassword(email, oldPassword, newPassword)
	@PutMapping("/updatePassword")
	public ResponseEntity<?> changePassword(Principal principal, @RequestBody UserDto userDto){
		String email = principal.getName();
		return userService.changePassword(email,userDto);
	}
	
	//forgotPassword(email)
	@GetMapping("/public/forgotPassword")
	public ResponseEntity<?> forgotPassword(@RequestParam String email){
		return userService.forgotPassword(email);
	}
	
	//resetPassword(token, newPassword)
	@PutMapping("/public/resetPassword")
	public ResponseEntity<?> resetPassword(@RequestParam String token, @RequestBody UserDto userDto){
		return userService.resetPassword(token,userDto);
	}
	
	//Role Upgrade Service
	//updateRole(String email, String newRole)
	
	//Status Management
	//deactivateUser(String email)
	//reactivateUser(String email)
}
