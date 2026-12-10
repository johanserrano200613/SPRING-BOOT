package com.campus.CampusTechHub.repository;

import com.campus.CampusTechHub.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    List<User> findAllByEmailIgnoreCase(String email);

    boolean existsByRole(com.campus.CampusTechHub.entity.Role role);
}
