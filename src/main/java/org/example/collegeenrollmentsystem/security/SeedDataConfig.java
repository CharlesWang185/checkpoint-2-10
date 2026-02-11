package org.example.collegeenrollmentsystem.security;

import org.example.collegeenrollmentsystem.model.Role;
import org.example.collegeenrollmentsystem.model.User;
import org.example.collegeenrollmentsystem.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class SeedDataConfig {
    @Bean
    public CommandLineRunner seedUsers(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            if (userRepository.count() > 0) {
                return;
            }

            createUser(userRepository, passwordEncoder, "officer@demo.edu", "OfficerPass1!", Role.OFFICER);
            createUser(userRepository, passwordEncoder, "teacher@demo.edu", "TeacherPass1!", Role.TEACHER);
            createUser(userRepository, passwordEncoder, "student@demo.edu", "StudentPass1!", Role.STUDENT);

            System.out.println("Seeded demo accounts:");
            System.out.println("OFFICER -> officer@demo.edu / OfficerPass1!");
            System.out.println("TEACHER -> teacher@demo.edu / TeacherPass1!");
            System.out.println("STUDENT -> student@demo.edu / StudentPass1!");
        };
    }

    private void createUser(UserRepository userRepository,
                            PasswordEncoder passwordEncoder,
                            String email,
                            String rawPassword,
                            Role role) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        userRepository.save(user);
    }
}
