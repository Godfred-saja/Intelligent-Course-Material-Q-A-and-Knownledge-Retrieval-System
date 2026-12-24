package com.courseqa.service;

import com.courseqa.dto.AuthResponse;
import com.courseqa.dto.LoginRequest;
import com.courseqa.dto.UserSummary;
import com.courseqa.exception.ForbiddenException;
import com.courseqa.model.User;
import com.courseqa.repository.UserRepository;
import com.courseqa.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

/**
 * Authenticates credentials and issues the JWT response. Password checking is
 * delegated to Spring Security's DaoAuthenticationProvider and BCrypt.
 */
@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final UserService userService;

    public AuthService(AuthenticationManager authenticationManager,
                       UserRepository userRepository,
                       JwtService jwtService,
                       UserService userService) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.userService = userService;
    }

    public AuthResponse login(LoginRequest request) {
        String username = request.username().trim();
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(username, request.password()));
        } catch (DisabledException ex) {
            throw ex;
        } catch (BadCredentialsException ex) {
            throw ex;
        } catch (AuthenticationException ex) {
            throw new BadCredentialsException("Invalid username or password.", ex);
        }

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BadCredentialsException("Invalid username or password."));
        String token = jwtService.generateToken(user);
        return new AuthResponse(token, jwtService.getExpirationMinutes(), userService.map(user));
    }

    public UserSummary me(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            throw new ForbiddenException("Authentication is required.");
        }
        return userService.current(authentication);
    }
}
