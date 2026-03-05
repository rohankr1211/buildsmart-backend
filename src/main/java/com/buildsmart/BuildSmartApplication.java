package com.buildsmart;

import com.buildsmart.entity.Role;
import com.buildsmart.entity.User;
import com.buildsmart.repository.UserRepository;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootApplication
public class BuildSmartApplication {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public BuildSmartApplication(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public static void main(String[] args) {
        SpringApplication.run(BuildSmartApplication.class, args);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void bootstrapAdmin() {
        if (!userRepository.existsByRole(Role.PLATFORM_ADMIN)) {
            User admin = User.builder()
                    .email("admin@buildsmart.io")
                    .password(passwordEncoder.encode("Admin@123"))
                    .role(Role.PLATFORM_ADMIN)
                    .company(null)
                    .active(true)
                    .firstLogin(false)
                    .build();
            userRepository.save(admin);
        }
    }
}


