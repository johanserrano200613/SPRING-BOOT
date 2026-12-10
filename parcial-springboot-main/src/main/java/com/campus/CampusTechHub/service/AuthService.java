package com.campus.CampusTechHub.service;

import com.campus.CampusTechHub.dto.LoginRequest;
import com.campus.CampusTechHub.dto.LoginResponse;
import com.campus.CampusTechHub.repository.UserRepository;
import com.campus.CampusTechHub.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository users;
    private final JwtService jwtService;

    public AuthService(AuthenticationManager authenticationManager, UserRepository users, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.users = users;
        this.jwtService = jwtService;
    }

    public LoginResponse login(LoginRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadCredentialsException("Credenciales inválidas");
        }
        var authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.email(), request.password()));
        var user = users.findByEmail(authentication.getName())
                .orElseThrow(() -> new BadCredentialsException("Credenciales inválidas"));
        return new LoginResponse(jwtService.generateToken(user.getId(), user.getRole()),
                "Bearer", user.getEmail(), user.getName(), user.getRole());
    }
}
