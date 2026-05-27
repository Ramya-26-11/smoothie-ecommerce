package com.smoothie.ecommerce.service;

import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.smoothie.ecommerce.dto.PaymentVerifyDTO;
import com.smoothie.ecommerce.exception.ResourceNotFoundException;
import com.smoothie.ecommerce.model.Order;
import com.smoothie.ecommerce.model.Payment;
import com.smoothie.ecommerce.repository.OrderRepository;
import com.smoothie.ecommerce.repository.PaymentRepository;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Map;

@Service
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepo;
    private final OrderRepository orderRepo;
    private final RazorpayClient razorpay;
    private final String keySecret;
    private final EmailService emailService;

    public PaymentService(PaymentRepository paymentRepo,
                          OrderRepository orderRepo,
                          EmailService emailService,
                          @Value("${razorpay.key.id}") String keyId,
                          @Value("${razorpay.key.secret}") String keySecret) throws RazorpayException {
        this.paymentRepo = paymentRepo;
        this.orderRepo = orderRepo;
        this.emailService = emailService;
        this.keySecret = keySecret;
        this.razorpay = new RazorpayClient(keyId, keySecret);
    }

    @Transactional
    public Map<String, String> createRazorpayOrder(Long orderId) {
        Order order = orderRepo.findById(orderId)
            .orElseThrow(() -> new ResourceNotFoundException("Order not found"));

        try {
            JSONObject options = new JSONObject();
            // Razorpay expects amount in paise
            options.put("amount", order.getTotalAmount().multiply(BigDecimal.valueOf(100)).intValue());
            options.put("currency", "INR");
            options.put("receipt", order.getOrderNumber());
            options.put("notes", new JSONObject().put("orderId", orderId));

            com.razorpay.Order razorpayOrder = razorpay.orders.create(options);
            String rzpOrderId = razorpayOrder.get("id");

            Payment payment = Payment.builder()
                .order(order)
                .razorpayOrderId(rzpOrderId)
                .amount(order.getTotalAmount())
                .currency("INR")
                .status(Payment.PaymentStatus.CREATED)
                .build();
            paymentRepo.save(payment);

            return Map.of("razorpayOrderId", rzpOrderId,
                          "amount", order.getTotalAmount().toString(),
                          "currency", "INR",
                          "orderNumber", order.getOrderNumber());
        } catch (RazorpayException e) {
            log.error("Failed to create Razorpay order: {}", e.getMessage());
            throw new RuntimeException("Payment initialization failed: " + e.getMessage());
        }
    }

    @Transactional
    public boolean verifyAndCapture(PaymentVerifyDTO dto) {
        Payment payment = paymentRepo.findByRazorpayOrderId(dto.getRazorpayOrderId())
            .orElseThrow(() -> new ResourceNotFoundException("Payment record not found"));

        if (!verifySignature(dto.getRazorpayOrderId(), dto.getRazorpayPaymentId(), dto.getRazorpaySignature())) {
            payment.setStatus(Payment.PaymentStatus.FAILED);
            paymentRepo.save(payment);
            return false;
        }

        payment.setRazorpayPaymentId(dto.getRazorpayPaymentId());
        payment.setRazorpaySignature(dto.getRazorpaySignature());
        payment.setStatus(Payment.PaymentStatus.PAID);
        paymentRepo.save(payment);

        Order order = payment.getOrder();
        order.setStatus(Order.OrderStatus.PROCESSING);
        orderRepo.save(order);
        emailService.sendOrderStatusUpdate(order);

        return true;
    }

    private boolean verifySignature(String razorpayOrderId, String razorpayPaymentId, String signature) {
        try {
            String data = razorpayOrderId + "|" + razorpayPaymentId;
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(keySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            String computed = HexFormat.of().formatHex(hash);
            return computed.equals(signature);
        } catch (Exception e) {
            log.error("Signature verification error: {}", e.getMessage());
            return false;
        }
    }
}
