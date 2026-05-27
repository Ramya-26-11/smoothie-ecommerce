package com.smoothie.ecommerce.service;

import com.smoothie.ecommerce.dto.CartItemDTO;
import com.smoothie.ecommerce.dto.OrderDTO;
import com.smoothie.ecommerce.exception.ResourceNotFoundException;
import com.smoothie.ecommerce.model.*;
import com.smoothie.ecommerce.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepo;
    private final OrderItemRepository orderItemRepo;
    private final ProductRepository productRepo;
    private final BackOrderRepository backOrderRepo;
    private final UserRepository userRepo;
    private final PricingService pricingService;
    private final EmailService emailService;

    private static final BigDecimal GST_RATE = new BigDecimal("0.18");

    @Value("${app.b2b.approval-threshold}")
    private BigDecimal approvalThreshold;

    @Transactional
    public Order placeOrder(String userEmail, OrderDTO dto) {
        User user = userRepo.findByEmail(userEmail)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        List<OrderItem> items = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        boolean hasBackOrder = false;

        for (CartItemDTO cartItem : dto.getItems()) {
            Product product = productRepo.findById(cartItem.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + cartItem.getProductId()));

            int requested = cartItem.getQuantity();
            int available = product.getStockQuantity();
            boolean isBackOrder = false;

            if (available < requested) {
                int backOrderQty = requested - available;
                if (!product.isBackOrderAllowed() || backOrderQty > product.getBackOrderLimit()) {
                    throw new IllegalStateException("Insufficient stock for " + product.getName() +
                        ". Available: " + available);
                }
                isBackOrder = true;
                hasBackOrder = true;
            }

            BigDecimal unitPrice = pricingService.resolvePrice(user, product, requested);
            BigDecimal totalPrice = unitPrice.multiply(BigDecimal.valueOf(requested));
            subtotal = subtotal.add(totalPrice);

            // Deduct available stock immediately
            int deduct = Math.min(available, requested);
            product.setStockQuantity(available - deduct);
            productRepo.save(product);

            items.add(OrderItem.builder()
                .product(product)
                .quantity(requested)
                .unitPrice(unitPrice)
                .totalPrice(totalPrice)
                .backOrder(isBackOrder)
                .build());
        }

        BigDecimal taxAmount = subtotal.multiply(GST_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalAmount = subtotal.add(taxAmount);

        // Determine if B2B order needs approval
        Order.OrderStatus initialStatus = Order.OrderStatus.PENDING;
        if (user.getUserType() == User.UserType.B2B
            && totalAmount.compareTo(approvalThreshold) > 0) {
            initialStatus = Order.OrderStatus.PENDING_APPROVAL;
        }

        Order order = Order.builder()
            .orderNumber(generateOrderNumber())
            .user(user)
            .orderType(user.getUserType() == User.UserType.B2B ? Order.OrderType.B2B : Order.OrderType.B2C)
            .status(initialStatus)
            .subtotal(subtotal)
            .taxAmount(taxAmount)
            .totalAmount(totalAmount)
            .shippingAddress(dto.getShippingAddress())
            .billingAddress(dto.getBillingAddress() != null ? dto.getBillingAddress() : dto.getShippingAddress())
            .notes(dto.getNotes())
            .paymentTerms(dto.getPaymentTerms())
            .build();

        Order savedOrder = orderRepo.save(order);

        for (OrderItem item : items) {
            item.setOrder(savedOrder);
            OrderItem savedItem = orderItemRepo.save(item);

            if (item.isBackOrder()) {
                BackOrder backOrder = BackOrder.builder()
                    .orderItem(savedItem)
                    .product(savedItem.getProduct())
                    .quantityOrdered(savedItem.getQuantity())
                    .build();
                backOrderRepo.save(backOrder);
            }
        }

        // Send emails asynchronously
        emailService.sendOrderConfirmation(savedOrder);
        if (hasBackOrder) {
            emailService.sendBackOrderNotification(savedOrder);
        }
        if (initialStatus == Order.OrderStatus.PENDING_APPROVAL) {
            emailService.sendB2BApprovalRequest(savedOrder);
        }

        return savedOrder;
    }

    @Transactional
    public Order updateStatus(Long orderId, Order.OrderStatus newStatus, String adminEmail) {
        Order order = getById(orderId);
        order.setStatus(newStatus);

        if (newStatus == Order.OrderStatus.APPROVED) {
            User admin = userRepo.findByEmail(adminEmail).orElse(null);
            order.setApprovedBy(admin != null ? admin.getId() : null);
            order.setApprovedAt(LocalDateTime.now());
        }

        Order saved = orderRepo.save(order);
        emailService.sendOrderStatusUpdate(saved);
        return saved;
    }

    public Order getById(Long id) {
        return orderRepo.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + id));
    }

    public Page<Order> getOrdersForUser(String email, Pageable pageable) {
        User user = userRepo.findByEmail(email)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return orderRepo.findByUserIdOrderByCreatedAtDesc(user.getId(), pageable);
    }

    public Page<Order> getPendingApprovals(Pageable pageable) {
        return orderRepo.findByStatusOrderByCreatedAtDesc(Order.OrderStatus.PENDING_APPROVAL, pageable);
    }

    public Page<Order> getAllOrders(Pageable pageable) {
        return orderRepo.findAll(pageable);
    }

    private String generateOrderNumber() {
        return "SK" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
               + String.format("%04d", (int)(Math.random() * 9999));
    }
}
