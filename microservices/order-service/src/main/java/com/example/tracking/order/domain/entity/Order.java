package com.example.tracking.order.domain.entity;

import java.math.BigDecimal;
import java.time.Instant;
import jakarta.persistence.*;

@Entity @Table(name = "orders")
public class Order {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
  @Column(nullable = false) private String productName;
  @Column(nullable = false, precision = 19, scale = 2) private BigDecimal amount;
  @Enumerated(EnumType.STRING) @Column(nullable = false) private OrderStatus status;
  @Column(nullable = false, updatable = false) private Instant createdAt;
  protected Order() { }
  public Order(String productName, BigDecimal amount) { this.productName = productName; this.amount = amount; this.status = OrderStatus.CREATED; this.createdAt = Instant.now(); }
  public Long getId() { return id; } public String getProductName() { return productName; } public BigDecimal getAmount() { return amount; } public OrderStatus getStatus() { return status; } public Instant getCreatedAt() { return createdAt; }
  public void markPaid() { status = OrderStatus.PAID; } public void markPaymentFailed() { status = OrderStatus.PAYMENT_FAILED; }
}
