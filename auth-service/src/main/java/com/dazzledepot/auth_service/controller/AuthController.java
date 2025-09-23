package com.dazzledepot.auth_service.controller;

import com.dazzledepot.auth_service.model.ResetToken;
import com.dazzledepot.auth_service.model.User;
import com.dazzledepot.auth_service.repository.ResetTokenRepository;
import com.dazzledepot.auth_service.repository.UserRepository;
import com.dazzledepot.auth_service.service.JwtService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    @Autowired
    private UserRepository userRepo;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private ResetTokenRepository resetTokenRepo;

    @Autowired
    private JavaMailSender mailSender;

    @PostMapping("/register")
    public ResponseEntity<String> register(@RequestBody User user) {
        if (userRepo.findByEmail(user.getEmail()).isPresent()) {
            return ResponseEntity.badRequest().body("Email already exists");
        }
        user.setPasswordHash(passwordEncoder.encode(user.getPasswordHash()));
        userRepo.save(user);
        String email= user.getEmail();
        String name= user.getName();
        sendWelcomeEmail(email, name);
        return ResponseEntity.ok("User registered successfully");
    }

    @PostMapping("/login")
    public ResponseEntity<String> login(@RequestBody User loginUser) {
        Optional<User> userOpt = userRepo.findByEmail(loginUser.getEmail());
        if (userOpt.isPresent() && passwordEncoder.matches(loginUser.getPasswordHash(), userOpt.get().getPasswordHash())) {
            String token = jwtService.generateJwtToken(userOpt.get().getId());
            return ResponseEntity.ok(token);
        }
        return ResponseEntity.status(401).body("Invalid email or password");
    }
    @PostMapping("/forgot-password")
    public String forgotPassword(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        Optional<User> user = userRepo.findByEmail(email);
        if (user.isPresent()) {
            String token = UUID.randomUUID().toString();
            ResetToken resetToken = new ResetToken(user.get().getId(), token, System.currentTimeMillis() + 3600000); // 1 hour expiration
            resetTokenRepo.save(resetToken);
            sendResetEmail(email, token);
            return "Reset link sent to email";
        }
        return "User not found";
    }

    @PostMapping("/reset-password")
    public String resetPassword(@RequestBody Map<String, String> request) {
        String token = request.get("token");
        String newPassword = request.get("newPassword");
        ResetToken resetToken = resetTokenRepo.findByToken(token);
        if (resetToken != null && resetToken.getExpiration() > System.currentTimeMillis()) {
            User user = userRepo.findById(resetToken.getUserId()).orElse(null);
            if (user != null) {
                user.setPasswordHash(new BCryptPasswordEncoder().encode(newPassword)); // Update password
                userRepo.save(user);
                resetTokenRepo.delete(resetToken);
                return "Password reset successful";
            }
        }
        return "Invalid or expired token";
    }

    private void sendResetEmail(String email, String token) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(email);
        message.setSubject("Password Reset");
        message.setText("Click this link to reset your password: http://localhost:3000/reset-password?token=" + token);
        mailSender.send(message);
    }
    private void sendWelcomeEmail(String email, String name) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(email);
        message.setSubject("Welcome to EasyBazaar!");
        message.setText(
                "Dear " + name + ",\n\n" +
                        "Welcome to EasyBazaar! We're thrilled to have you on board. You can now log in to your account and start shopping.\n\n" +
                        "Click here to log in: http://localhost:3000/login\n\n" +
                        "Best regards,\n" +
                        "The EasyBazaar Team"
        );
        mailSender.send(message);
    }
}