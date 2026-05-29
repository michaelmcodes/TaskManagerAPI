package com.michaelmark.api4.config;

import com.michaelmark.api4.repository.UserRepository;
import com.michaelmark.api4.service.UserService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class StartUpRunner implements CommandLineRunner {

    private final UserService userService;
    private final UserRepository userRepository;

    public StartUpRunner(UserService userService, UserRepository userRepository) {
        this.userService = userService;
        this.userRepository = userRepository;
    }

    @Override
    public void run(String... args) throws Exception {
        if(userRepository.count() == 0){
            userService.register("Mike", "hello","ROLE_ADMIN");
            userService.register("Ezinne", "hello", "ROLE_USER");
        }
    }
}
