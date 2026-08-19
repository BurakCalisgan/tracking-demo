package com.example.tracking.order.api.controller;
import java.util.List;
import com.example.tracking.order.api.model.*;
import com.example.tracking.order.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/orders")
public class OrderController {
  private final OrderService service; public OrderController(OrderService service) { this.service = service; }
  @GetMapping public List<OrderResponse> all() { return service.findAll(); }
  @GetMapping("/{id}") public OrderResponse one(@PathVariable Long id) { return service.findById(id); }
  @PostMapping public ResponseEntity<OrderResponse> create(@Valid @RequestBody CreateOrderRequest request) { return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request)); }
}
