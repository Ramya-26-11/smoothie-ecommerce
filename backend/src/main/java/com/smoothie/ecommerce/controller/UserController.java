package com.smoothie.ecommerce.controller;

import com.smoothie.ecommerce.dto.PricingDTO;
import com.smoothie.ecommerce.dto.TierPricingDTO;
import com.smoothie.ecommerce.exception.ResourceNotFoundException;
import com.smoothie.ecommerce.model.User;
import com.smoothie.ecommerce.model.UserPricing;
import com.smoothie.ecommerce.model.TierPricing;
import com.smoothie.ecommerce.repository.UserRepository;
import com.smoothie.ecommerce.service.PricingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepo;
    private final PricingService pricingService;

    @GetMapping("/users/me")
    public ResponseEntity<User> me(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepo.findByEmail(userDetails.getUsername())
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setPassword(null);
        return ResponseEntity.ok(user);
    }

    // Admin: list all users
    @GetMapping("/admin/users")
    @PreAuthorize("hasRole('ADMIN')")
    public List<User> listAll() {
        List<User> users = userRepo.findAll();
        users.forEach(u -> u.setPassword(null));
        return users;
    }

    @GetMapping("/admin/users/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public User getUser(@PathVariable Long id) {
        User user = userRepo.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setPassword(null);
        return user;
    }

    // Admin: set custom price for a specific user/product pair
    @PostMapping("/admin/pricing/user")
    @PreAuthorize("hasRole('ADMIN')")
    public UserPricing setUserPrice(@Valid @RequestBody PricingDTO dto) {
        return pricingService.setUserPrice(dto);
    }

    // Admin: add tier/bulk pricing rule
    @PostMapping("/admin/pricing/tier")
    @PreAuthorize("hasRole('ADMIN')")
    public TierPricing addTierPricing(@Valid @RequestBody TierPricingDTO dto) {
        return pricingService.addTierPricing(dto);
    }

    @PatchMapping("/admin/users/{id}/activate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> toggleActive(@PathVariable Long id, @RequestParam boolean active) {
        User user = userRepo.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setActive(active);
        userRepo.save(user);
        return ResponseEntity.ok().build();
    }
}
