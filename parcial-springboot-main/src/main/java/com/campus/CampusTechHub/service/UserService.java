package com.campus.CampusTechHub.service;

import com.campus.CampusTechHub.dto.UserRequest;
import com.campus.CampusTechHub.dto.UserResponse;
import com.campus.CampusTechHub.entity.User;
import com.campus.CampusTechHub.repository.UserRepository;
import com.campus.CampusTechHub.util.EmailAddress;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;


@Service
@Validated
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse createUser(UserRequest request){
        String email = EmailAddress.canonicalize(request.email());
        if (userRepository.findAllByEmailIgnoreCase(email).stream()
                .anyMatch(user -> EmailAddress.canonicalize(user.getEmail()).equals(email))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,"El correo ya esta registrado");
        }
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"La contraseña no puede superar los 72 bytes en UTF-8");
        }

        String passwordHash = passwordEncoder.encode(request.password());

        User user = new User(
            null,
                request.name(),
                email,
                passwordHash,
                request.role()
        );

        User savedUser = userRepository.save(user);

        return new UserResponse(
                savedUser.getId(),
                savedUser.getName(),
                savedUser.getEmail(),
                savedUser.getRole()
        );

    }

}
