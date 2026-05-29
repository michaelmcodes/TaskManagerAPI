package com.michaelmark.api4.service;

import com.michaelmark.api4.model.User;
import com.michaelmark.api4.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;


    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public User register(String username, String rawPassword, String role) {
        String hashed = passwordEncoder.encode(rawPassword);
        User user = User.builder()
                .username(username)
                .password(hashed)
                .role(role)
                .build();

        return userRepository.save(user);
    }
}
