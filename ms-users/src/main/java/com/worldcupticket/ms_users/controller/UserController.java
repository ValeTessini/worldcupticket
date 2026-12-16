package com.worldcupticket.ms_users.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.worldcupticket.ms_users.dto.UpdateProfileRequestDTO;
import com.worldcupticket.ms_users.dto.UserDTO;
import com.worldcupticket.ms_users.service.UserService;

import lombok.AllArgsConstructor;

import jakarta.validation.Valid;

@RestController
@AllArgsConstructor
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public ResponseEntity<UserDTO> getCurrentUser(Authentication authentication) {
        return ResponseEntity.ok(userService.getUserById(Long.parseLong(authentication.getName())));
    }

    @PutMapping("/me")
    public ResponseEntity<UserDTO> updateCurrentUser(Authentication authentication, @Valid @RequestBody UpdateProfileRequestDTO request) {
        return ResponseEntity.ok(userService.updateProfile(Long.parseLong(authentication.getName()), request));
    }
}
