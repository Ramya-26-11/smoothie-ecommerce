package com.smoothie.ecommerce.controller;

import com.smoothie.ecommerce.dto.OrderDTO;
import com.smoothie.ecommerce.model.Order;
import com.smoothie.ecommerce.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<Order> place(
            @Valid @RequestBody OrderDTO dto,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(orderService.placeOrder(userDetails.getUsername(), dto));
    }

    @GetMapping("/my")
    public Page<Order> myOrders(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return orderService.getOrdersForUser(userDetails.getUsername(),
            PageRequest.of(page, size, Sort.by("createdAt").descending()));
    }

    @GetMapping("/{id}")
    public Order getOne(@PathVariable Long id,
                        @AuthenticationPrincipal UserDetails userDetails) {
        Order order = orderService.getById(id);
        // Users can only see their own orders; admins can see all
        if (!order.getUser().getEmail().equals(userDetails.getUsername()) &&
            userDetails.getAuthorities().stream().noneMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
            throw new org.springframework.security.access.AccessDeniedException("Access denied");
        }
        return order;
    }

    // Admin: list all orders
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Page<Order> all(@RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "20") int size) {
        return orderService.getAllOrders(PageRequest.of(page, size, Sort.by("createdAt").descending()));
    }

    // Admin: list orders pending B2B approval
    @GetMapping("/pending-approval")
    @PreAuthorize("hasRole('ADMIN')")
    public Page<Order> pendingApprovals(@RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "20") int size) {
        return orderService.getPendingApprovals(PageRequest.of(page, size, Sort.by("createdAt").descending()));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public Order updateStatus(@PathVariable Long id,
                               @RequestParam Order.OrderStatus status,
                               @AuthenticationPrincipal UserDetails userDetails) {
        return orderService.updateStatus(id, status, userDetails.getUsername());
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public Order approve(@PathVariable Long id,
                          @AuthenticationPrincipal UserDetails userDetails) {
        return orderService.updateStatus(id, Order.OrderStatus.APPROVED, userDetails.getUsername());
    }
}
