package com.cook.servers.dto.auth;

public record AuthResponse(
        String tokenName,
        String tokenValue,
        Long userId,
        String username
) {}
