package com.courseqa.dto;

public record UserSummary(
        Long id,
        String username,
        String fullName,
        String email,
        String role,
        String roleDisplayName,
        boolean active
) {
}
