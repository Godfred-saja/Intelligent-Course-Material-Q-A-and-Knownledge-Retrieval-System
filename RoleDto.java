package com.courseqa.dto;

public record RoleDto(
        Long id,
        String name,
        String displayName,
        String description,
        long userCount
) {
}
