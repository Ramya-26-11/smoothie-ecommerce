package com.smoothie.ecommerce.service;

import com.smoothie.ecommerce.model.Order;
import com.smoothie.ecommerce.model.OrderItem;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String from;

    @Async
    public void sendOrderConfirmation(Order order) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(order.getUser().getEmail());
            helper.setSubject("Order Confirmed - SmoothiE #" + order.getOrderNumber());
            helper.setText(buildOrderConfirmationHtml(order), true);
            mailSender.send(message);
        } catch (Exception e) {
            log.error("Failed to send order confirmation email for order {}: {}", order.getOrderNumber(), e.getMessage());
        }
    }

    @Async
    public void sendOrderStatusUpdate(Order order) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(order.getUser().getEmail());
            helper.setSubject("Order Update - SmoothiE #" + order.getOrderNumber());
            helper.setText(buildStatusUpdateHtml(order), true);
            mailSender.send(message);
        } catch (Exception e) {
            log.error("Failed to send status update email for order {}: {}", order.getOrderNumber(), e.getMessage());
        }
    }

    @Async
    public void sendBackOrderNotification(Order order) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(order.getUser().getEmail());
            helper.setSubject("Back-Order Notice - SmoothiE #" + order.getOrderNumber());
            helper.setText(buildBackOrderHtml(order), true);
            mailSender.send(message);
        } catch (Exception e) {
            log.error("Failed to send back-order email for order {}: {}", order.getOrderNumber(), e.getMessage());
        }
    }

    @Async
    public void sendB2BApprovalRequest(Order order) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(order.getUser().getEmail());
            helper.setSubject("B2B Order Awaiting Approval - SmoothiE #" + order.getOrderNumber());
            helper.setText(buildApprovalRequestHtml(order), true);
            mailSender.send(message);
        } catch (Exception e) {
            log.error("Failed to send approval request email for order {}: {}", order.getOrderNumber(), e.getMessage());
        }
    }

    private String buildOrderConfirmationHtml(Order order) {
        StringBuilder sb = new StringBuilder();
        sb.append(emailHeader());
        sb.append("<h2 style='color:#2e7d32;'>Order Confirmed! 🥤</h2>");
        sb.append("<p>Dear ").append(order.getUser().getName()).append(",</p>");
        sb.append("<p>Thank you for your order. Here are the details:</p>");
        sb.append(orderTable(order));
        sb.append("<p><strong>Total: ₹").append(order.getTotalAmount()).append("</strong></p>");
        sb.append(emailFooter());
        return sb.toString();
    }

    private String buildStatusUpdateHtml(Order order) {
        StringBuilder sb = new StringBuilder();
        sb.append(emailHeader());
        sb.append("<h2 style='color:#1565c0;'>Order Status Update</h2>");
        sb.append("<p>Dear ").append(order.getUser().getName()).append(",</p>");
        sb.append("<p>Your order <strong>#").append(order.getOrderNumber())
          .append("</strong> status has been updated to: <strong>")
          .append(order.getStatus().name()).append("</strong></p>");
        sb.append(emailFooter());
        return sb.toString();
    }

    private String buildBackOrderHtml(Order order) {
        StringBuilder sb = new StringBuilder();
        sb.append(emailHeader());
        sb.append("<h2 style='color:#e65100;'>Back-Order Notice</h2>");
        sb.append("<p>Dear ").append(order.getUser().getName()).append(",</p>");
        sb.append("<p>Some items in your order <strong>#").append(order.getOrderNumber())
          .append("</strong> are on back-order. We'll ship them as soon as they are available.</p>");
        sb.append(orderTable(order));
        sb.append(emailFooter());
        return sb.toString();
    }

    private String buildApprovalRequestHtml(Order order) {
        StringBuilder sb = new StringBuilder();
        sb.append(emailHeader());
        sb.append("<h2 style='color:#6a1b9a;'>B2B Order Submitted for Approval</h2>");
        sb.append("<p>Dear ").append(order.getUser().getName()).append(",</p>");
        sb.append("<p>Your order <strong>#").append(order.getOrderNumber())
          .append("</strong> of ₹").append(order.getTotalAmount())
          .append(" has been submitted and is awaiting approval. You will receive an update shortly.</p>");
        sb.append(emailFooter());
        return sb.toString();
    }

    private String orderTable(Order order) {
        StringBuilder sb = new StringBuilder();
        sb.append("<table style='width:100%;border-collapse:collapse;margin:16px 0'>");
        sb.append("<tr style='background:#f5f5f5'><th style='padding:8px;text-align:left;border:1px solid #ddd'>Product</th>")
          .append("<th style='padding:8px;border:1px solid #ddd'>Qty</th>")
          .append("<th style='padding:8px;border:1px solid #ddd'>Price</th></tr>");
        for (OrderItem item : order.getOrderItems()) {
            sb.append("<tr>")
              .append("<td style='padding:8px;border:1px solid #ddd'>").append(item.getProduct().getName())
              .append(item.isBackOrder() ? " <span style='color:#e65100'>(Back-order)</span>" : "").append("</td>")
              .append("<td style='padding:8px;border:1px solid #ddd;text-align:center'>").append(item.getQuantity()).append("</td>")
              .append("<td style='padding:8px;border:1px solid #ddd;text-align:right'>₹").append(item.getTotalPrice()).append("</td>")
              .append("</tr>");
        }
        sb.append("</table>");
        return sb.toString();
    }

    private String emailHeader() {
        return "<div style='font-family:Arial,sans-serif;max-width:600px;margin:0 auto;padding:24px'>" +
               "<div style='background:#2e7d32;padding:16px;border-radius:8px 8px 0 0;text-align:center'>" +
               "<h1 style='color:#fff;margin:0;font-size:28px'>SmoothiE</h1>" +
               "<p style='color:#c8e6c9;margin:4px 0 0 0'>Fresh. Healthy. Delivered.</p>" +
               "</div><div style='background:#fff;padding:24px;border:1px solid #e0e0e0;border-radius:0 0 8px 8px'>";
    }

    private String emailFooter() {
        return "<hr style='border:none;border-top:1px solid #e0e0e0;margin:24px 0'>" +
               "<p style='color:#757575;font-size:12px;text-align:center'>SmoothiE — India's Healthy Smoothie Store<br>" +
               "If you have any questions, reply to this email or contact support@smoothie.in</p>" +
               "</div></div>";
    }
}
