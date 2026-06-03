package com.livestreaming.LiveServer.controllers;

import com.livestreaming.LiveServer.security.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // Hardcoded admin for now — moves to database in Option B
    private static final String ADMIN_USERNAME = "admin";
    private static final String ADMIN_PASSWORD_HASH =
//            "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";
    "$2a$10$9kbnnOLoz4Gt3u35Kyl2Gu4H6NdMktxymIPW0/OZeBvj2vM/dD/TW";
    // Above hash = bcrypt of "admin123" — change this before deploying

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

        return ResponseEntity.status(401)
                .body(Map.of("error", "Invalid credentials"));
    }
}