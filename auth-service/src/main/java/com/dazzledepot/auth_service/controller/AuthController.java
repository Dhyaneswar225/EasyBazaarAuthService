package com.dazzledepot.auth_service.controller;

import com.dazzledepot.auth_service.model.ResetToken;
import com.dazzledepot.auth_service.model.User;
import com.dazzledepot.auth_service.repository.ResetTokenRepository;
import com.dazzledepot.auth_service.repository.UserRepository;
import com.dazzledepot.auth_service.service.JwtService;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.web.bind.annotation.*;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;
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

    @Autowired
    private SpringTemplateEngine templateEngine;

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
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setTo(email);
            helper.setSubject("Reset Your Password - EasyBazaar");

            Context context = new Context();
            context.setVariable("resetUrl", "http://localhost:3000/reset-password?token=" + token);

            String htmlContent = templateEngine.process("reset-password-email", context);
            helper.setText(htmlContent, true);

            mailSender.send(message);
        } catch (Exception e) {
            e.printStackTrace(); // log properly in production
        }
    }

    private void sendWelcomeEmail(String email, String name) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setTo(email);
            helper.setSubject("Welcome to EasyBazaar!");

            Context context = new Context();
            context.setVariable("name", name);
            context.setVariable("loginUrl", "http://localhost:3000/login");

            String htmlContent = templateEngine.process("welcome-email", context);
            helper.setText(htmlContent, true);

            mailSender.send(message);
        } catch (Exception e) {
            e.printStackTrace(); // Log properly in production
        }
    }
}