package com.project.acousticguard.auth.dto;

public record AuthResponse(
        String token,
        String email,
        String name,
        String role
) {}
