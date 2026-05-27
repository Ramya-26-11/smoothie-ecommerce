package com.smoothie.ecommerce.controller;

import com.smoothie.ecommerce.dto.PaymentVerifyDTO;
import com.smoothie.ecommerce.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/create/{orderId}")
    public ResponseEntity<Map<String, String>> createOrder(@PathVariable Long orderId) {
        return ResponseEntity.ok(paymentService.createRazorpayOrder(orderId));
    }

    @PostMapping("/verify")
    public ResponseEntity<Map<String, Object>> verify(@Valid @RequestBody PaymentVerifyDTO dto) {
        boolean success = paymentService.verifyAndCapture(dto);
        return ResponseEntity.ok(Map.of("success", success,
            "message", success ? "Payment verified successfully" : "Payment verification failed"));
    }
}
