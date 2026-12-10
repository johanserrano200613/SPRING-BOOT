package com.campus.CampusTechHub.config;

import com.campus.CampusTechHub.repository.UserRepository;
import com.campus.CampusTechHub.entity.User;
import com.campus.CampusTechHub.security.JwtAuthenticationFilter;
import com.campus.CampusTechHub.security.JwtService;
import com.campus.CampusTechHub.util.EmailAddress;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;

import java.time.Clock;
import java.time.Duration;

@Configuration
public class SecurityConfig {

    @Bean
    UserDetailsService userDetailsService(UserRepository users) {
        return email -> {
            User user = findUserForLogin(users, email);
            return org.springframework.security.core.userdetails.User
                    .withUsername(user.getEmail())
                    .password(user.getPasswordHash())
                    .roles(user.getRole().name())
                    .build();
        };
    }

    private static User findUserForLogin(UserRepository users, String email) {
        return users.findByEmail(email).orElseGet(() -> {
            String canonicalEmail = EmailAddress.canonicalize(email);
            var matches = users.findAllByEmailIgnoreCase(canonicalEmail).stream()
                    .filter(user -> EmailAddress.canonicalize(user.getEmail()).equals(canonicalEmail))
                    .toList();
            if (matches.size() != 1) {
                throw new UsernameNotFoundException(matches.isEmpty()
                        ? "Cuenta no encontrada" : "Correo ambiguo");
            }
            return matches.getFirst();
        });
    }

    @Bean
    AuthenticationProvider authenticationProvider(UserDetailsService users, PasswordEncoder encoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(encoder);
        return provider;
    }

    @Bean
    AuthenticationManager authenticationManager(AuthenticationProvider provider) {
        return new ProviderManager(provider);
    }

    @Bean
    JwtService jwtService(
            @Value("${JWT_SECRET_BASE64}") String secret,
            @Value("${JWT_ISSUER:campustech-hub}") String issuer,
            @Value("${JWT_AUDIENCE:campustech-hub-api}") String audience,
            @Value("${JWT_TTL_SECONDS:1800}") long lifetimeSeconds
    ) {
        return new JwtService(secret, issuer, audience, Duration.ofSeconds(lifetimeSeconds), Clock.systemUTC());
    }

    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            CorsConfigurationSource corsConfigurationSource,
            JwtService jwtService,
            UserDetailsService users,
            UserRepository userRepository,
            SecurityErrorHandler errors
    ) {
        return http
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(errors)
                        .accessDeniedHandler(errors))
                .authorizeHttpRequests(rules -> rules
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/users", "/api/workshops").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/workshops/{id}").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/workshops/{id}/status").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/workshops/{id}/enrollments").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/workshops/{id}/enroll").hasRole("USER")
                        .requestMatchers(HttpMethod.DELETE, "/api/workshops/{id}/enroll").hasRole("USER")
                        .requestMatchers(HttpMethod.GET, "/api/enrollments/my").hasRole("USER")
                        .requestMatchers(HttpMethod.GET, "/api/workshops", "/api/workshops/{id}").hasAnyRole("ADMIN", "USER")
                        .anyRequest().denyAll())
                .addFilterBefore(new JwtAuthenticationFilter(jwtService, userRepository, errors),
                        UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}
