package com.courseqa.dto;

public record AuthResponse(
        String token,
        long expiresInMinutes,
        UserSummary user
) {
}
