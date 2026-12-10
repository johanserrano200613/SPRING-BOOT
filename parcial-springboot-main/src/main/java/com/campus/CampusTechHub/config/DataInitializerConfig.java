package com.campus.CampusTechHub.config;

import com.campus.CampusTechHub.entity.Role;
import com.campus.CampusTechHub.entity.User;
import com.campus.CampusTechHub.repository.UserRepository;
import com.campus.CampusTechHub.dto.UserRequest;
import com.campus.CampusTechHub.util.EmailAddress;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import jakarta.validation.Validator;

import java.nio.charset.StandardCharsets;

@Configuration
public class DataInitializerConfig {

    @Bean
    public CommandLineRunner createDefaultAdmin(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            Validator validator,
            @Value("${app.admin.name:}") String adminName,
            @Value("${app.admin.email:}") String adminEmail,
            @Value("${app.admin.password:}") String adminPassword
    ) {
        return args -> {
            if (userRepository.existsByRole(Role.ADMIN)) {
                return;
            }

            String email = EmailAddress.canonicalize(adminEmail);
            var request = new UserRequest(adminName, email, adminPassword, Role.ADMIN);
            if (!validator.validate(request).isEmpty()
                    || adminPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
                throw new IllegalStateException("La configuración ADMIN_NAME, ADMIN_EMAIL o ADMIN_PASSWORD es inválida");
            }
            if (userRepository.findAllByEmailIgnoreCase(email).stream()
                    .anyMatch(user -> EmailAddress.canonicalize(user.getEmail()).equals(email))) {
                throw new IllegalStateException("ADMIN_EMAIL ya pertenece a una cuenta existente");
            }

            User admin = new User(null, adminName, email, passwordEncoder.encode(adminPassword), Role.ADMIN);
            userRepository.save(admin);
        };
    }
}
