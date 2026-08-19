package com.example.tracking.payment.api.exception;
import java.util.Map;
import com.example.tracking.payment.service.PaymentService;
import org.springframework.http.*; import org.springframework.web.bind.annotation.*;
@RestControllerAdvice
public class ApiExceptionHandler { @ExceptionHandler(PaymentService.PaymentFailedException.class) ResponseEntity<Map<String,String>> paymentFailure(RuntimeException ex) { return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error", ex.getMessage())); } }
