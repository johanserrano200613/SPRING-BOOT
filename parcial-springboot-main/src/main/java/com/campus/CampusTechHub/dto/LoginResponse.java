package com.campus.CampusTechHub.dto;

import com.campus.CampusTechHub.entity.Role;

public record LoginResponse(String token, String tokenType, String email, String name, Role role) {}
