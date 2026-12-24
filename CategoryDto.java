package com.courseqa.dto;

public record CategoryDto(
        Long id,
        String name,
        String description,
        long courseCount
) {
}
