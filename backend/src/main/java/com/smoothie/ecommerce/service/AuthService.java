package com.smoothie.ecommerce.service;

import com.smoothie.ecommerce.config.JwtUtil;
import com.smoothie.ecommerce.dto.JwtResponse;
import com.smoothie.ecommerce.dto.LoginRequest;
import com.smoothie.ecommerce.dto.RegisterRequest;
import com.smoothie.ecommerce.model.User;
import com.smoothie.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authManager;
    private final UserDetailsServiceImpl userDetailsService;

    @Transactional
    public User register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalStateException("Email already registered");
        }
        User user = User.builder()
            .name(request.getName())
            .email(request.getEmail())
            .password(passwordEncoder.encode(request.getPassword()))
            .phone(request.getPhone())
            .userType(request.getUserType() != null ? request.getUserType() : User.UserType.B2C)
            .companyName(request.getCompanyName())
            .gstNumber(request.getGstNumber())
            .active(true)
            .build();
        return userRepository.save(user);
    }

    public JwtResponse login(LoginRequest request) {
        authManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );
        UserDetails userDetails = userDetailsService.loadUserByUsername(request.getEmail());
        String token = jwtUtil.generateToken(userDetails);
        User user = userRepository.findByEmail(request.getEmail()).orElseThrow();
        return new JwtResponse(token, user.getId(), user.getName(), user.getEmail(), user.getUserType());
    }
}
