package com.example.tracking.payment.api.model;
import java.math.BigDecimal; import jakarta.validation.constraints.*;
public record PaymentRequest(@NotNull @Positive Long orderId, @NotNull @Positive BigDecimal amount) { }
