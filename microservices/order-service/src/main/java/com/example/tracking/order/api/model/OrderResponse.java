package com.example.tracking.order.api.model;
import java.math.BigDecimal; import java.time.Instant;
import com.example.tracking.order.domain.entity.*;
public record OrderResponse(Long id, String productName, BigDecimal amount, OrderStatus status, Instant createdAt) { public static OrderResponse from(Order o) { return new OrderResponse(o.getId(), o.getProductName(), o.getAmount(), o.getStatus(), o.getCreatedAt()); } }
