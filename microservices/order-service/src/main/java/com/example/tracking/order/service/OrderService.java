package com.example.tracking.order.service;

import java.util.List;
import com.example.tracking.order.api.model.*;
import com.example.tracking.order.domain.entity.Order;
import com.example.tracking.order.domain.repository.OrderRepository;
import io.micrometer.core.instrument.*;
import io.micrometer.observation.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrderService {
  private final OrderRepository orders;
  private final RestClient paymentClient;
  private final ObservationRegistry observations;
  private final Counter created;
  private final Counter failed;
  private final Timer processing;

  public OrderService(OrderRepository orders, RestClient.Builder builder,ObservationRegistry observations, MeterRegistry meters, @Value("${payment.service.url:http://localhost:8081}") String paymentUrl) {
    this.orders = orders;
    this.paymentClient = builder.baseUrl(paymentUrl).build();
    this.observations = observations;
    this.created = Counter.builder("orders.created").description("Successfully created orders").register(meters);
    this.failed = Counter.builder("orders.failed").description("Orders whose payment failed").register(meters);
    this.processing = Timer.builder("order.processing.duration").description("Order processing duration")
        .publishPercentileHistogram().register(meters);
  }

  public List<OrderResponse> findAll() {
    return orders.findAll().stream().map(OrderResponse::from).toList();
  }

  public OrderResponse findById(Long id) {
    return OrderResponse.from(
        orders.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found")));
  }

  public OrderResponse create(CreateOrderRequest request) {
    return processing.record(() -> Observation.createNotStarted("order.validate", observations).observe(() -> {
      Order candidate = new Order(request.productName(), request.amount());
      Order order = Observation.createNotStarted("order.persist", observations).observe(() -> orders.save(candidate));
      try {
        final Order persisted = order;
        Observation.createNotStarted("order.process-payment", observations)
            .observe(() -> paymentClient.post()
                .uri(uri -> uri.path("/api/payments").queryParam("fail", Boolean.TRUE.equals(request.paymentFail()))
                    .queryParam("slow", Boolean.TRUE.equals(request.paymentSlow())).build())
                .body(new PaymentRequest(persisted.getId(), persisted.getAmount())).retrieve().toBodilessEntity());
        order.markPaid();
        created.increment();
      } catch (RuntimeException ex) {
        order.markPaymentFailed();
        failed.increment();
      }
      return OrderResponse.from(orders.save(order));
    }));
  }

  private record PaymentRequest(Long orderId, java.math.BigDecimal amount) {
  }
}
