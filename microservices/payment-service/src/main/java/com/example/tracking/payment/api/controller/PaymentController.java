package com.example.tracking.payment.api.controller;
import com.example.tracking.payment.api.model.PaymentRequest;
import com.example.tracking.payment.service.PaymentService;
import jakarta.validation.Valid; import org.springframework.http.HttpStatus; import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/payments")
public class PaymentController {
  private final PaymentService service; public PaymentController(PaymentService service) { this.service = service; }
  @PostMapping @ResponseStatus(HttpStatus.NO_CONTENT) void pay(@Valid @RequestBody PaymentRequest request, @RequestParam(defaultValue = "false") boolean fail, @RequestParam(defaultValue = "false") boolean slow) { service.process(request, fail, slow); }
}
