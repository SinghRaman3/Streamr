package com.livestreaming.LiveServer.controllers;

import com.livestreaming.LiveServer.services.CacheService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.livestreaming.LiveServer.security.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private static final Logger log = LoggerFactory.getLogger(CacheService.class);

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // Hardcoded admin for now
    private static final String ADMIN_USERNAME = "admin";
    private static final String ADMIN_PASSWORD_HASH =
    "$2a$10$9kbnnOLoz4Gt3u35Kyl2Gu4H6NdMktxymIPW0/OZeBvj2vM/dD/TW";

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        String password = body.get("password");

        if (ADMIN_USERNAME.equals(username)
                && passwordEncoder.matches(password, ADMIN_PASSWORD_HASH)) {
            String token = jwtUtil.generateToken(username);
            return ResponseEntity.ok(Map.of(
                    "token", token,
                    "username", username
            ));
        }

        log.warn("Failed login attempt. Username: {}", username);
        return ResponseEntity.status(401)
                .body(Map.of("error", "Invalid credentials"));
    }
}