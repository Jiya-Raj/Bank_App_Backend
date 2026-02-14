package com.app.service;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.app.dto.ClerkRequestDto;
import com.app.entities.User;
import com.app.enums.Role;
import com.app.repo.UserRepo;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepo userRepo;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(UserRepo userRepo,
                           PasswordEncoder passwordEncoder) {
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
    }

    @PreAuthorize("hasRole('MANAGER')")
    @Override
    public void createClerk(ClerkRequestDto dto) {

        if (userRepo.findByUsername(dto.getUsername()).isPresent()) {
            throw new IllegalArgumentException("Username already exists");
        }

        User clerk = new User();
        clerk.setUsername(dto.getUsername());
        clerk.setPassword(passwordEncoder.encode(dto.getPassword()));
        clerk.setRole(Role.CLERK);

        userRepo.save(clerk);
    }

    @PreAuthorize("hasRole('MANAGER')")
    @Override
    public void deleteClerk(String username) {

        User user = userRepo.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Clerk not found"));

        if (user.getRole() != Role.CLERK) {
            throw new IllegalArgumentException("Only clerks can be deleted");
        }

        userRepo.delete(user);
    }

    @PreAuthorize("hasRole('MANAGER')")
    @Override
    public List<String> getAllClerks() {
        return userRepo.findByRole(Role.CLERK)
                .stream()
                .map(User::getUsername)
                .toList();
    }
}
