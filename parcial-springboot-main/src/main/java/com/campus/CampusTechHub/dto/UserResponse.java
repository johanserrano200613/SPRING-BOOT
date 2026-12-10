package com.campus.CampusTechHub.dto;

import com.campus.CampusTechHub.entity.Role;

public record UserResponse(
        Long id,
        String name,
        String email,
        Role role
) {
}
