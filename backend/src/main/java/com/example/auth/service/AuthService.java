package com.example.auth.service;

import com.example.auth.model.User;
import com.example.auth.repository.UserRepository;
import com.example.auth.security.JwtUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/* 登录功能已取消
@Service
*/
public class AuthService {

    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);

    /* 登录功能已取消
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtils jwtUtils;

    @Autowired
    private AuthenticationManager authenticationManager;
    */

    /* 登录功能已取消
    public Map<String, String> register(String username, String password, String email) {
        Map<String, String> response = new HashMap<>();

        if (userRepository.existsByUsername(username)) {
            response.put("error", "Username already exists");
            return response;
        }

        if (userRepository.existsByEmail(email)) {
            response.put("error", "Email already exists");
            return response;
        }

        User user = new User(username, passwordEncoder.encode(password), email);
        userRepository.save(user);

        String token = jwtUtils.generateToken(username);
        response.put("message", "User registered successfully");
        response.put("token", token);
        response.put("username", username);
        return response;
    }

    public Map<String, String> login(String username, String password) {
        Map<String, String> response = new HashMap<>();

        // 临时调试：检查用户是否存在
        Optional<User> userOpt = userRepository.findByUsername(username);
        if (!userOpt.isPresent()) {
            logger.warn("Login failed: user '{}' not found in database", username);
            response.put("error", "Invalid username or password");
            return response;
        }

        User user = userOpt.get();
        boolean passwordMatches = passwordEncoder.matches(password, user.getPassword());
        logger.info("User '{}' found. Password matches: {}", username, passwordMatches);
        logger.info("Stored password hash: {}", user.getPassword());

        try {
            Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(username, password));

            String token = jwtUtils.generateToken(username);
            response.put("token", token);
            response.put("username", username);
            response.put("message", "Login successful");
        } catch (AuthenticationException e) {
            logger.error("Authentication failed for user '{}': {}", username, e.getMessage());
            response.put("error", "Invalid username or password");
        }

        return response;
    }
    */
}
