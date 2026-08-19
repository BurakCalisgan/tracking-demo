package com.example.tracking.order.api.model;
import java.math.BigDecimal;
import jakarta.validation.constraints.*;
public record CreateOrderRequest(@NotBlank String productName, @NotNull @Positive BigDecimal amount, Boolean paymentFail, Boolean paymentSlow) { }
