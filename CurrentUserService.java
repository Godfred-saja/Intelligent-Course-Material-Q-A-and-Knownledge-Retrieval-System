package com.courseqa.service;

import com.courseqa.exception.ForbiddenException;
import com.courseqa.model.User;
import com.courseqa.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

/**
 * Loads the database user for the authenticated principal. Controllers pass the
 * Authentication supplied by Spring Security.
 */
@Service
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User require(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getName())) {
            throw new ForbiddenException("Authentication is required.");
        }
        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ForbiddenException("The authenticated account no longer exists."));
        if (!user.isActive()) {
            throw new ForbiddenException("This account is inactive.");
        }
        return user;
    }
}
