package com.example.tracking.payment.service;

import com.example.tracking.payment.api.model.PaymentRequest;
import io.micrometer.core.instrument.*;
import io.micrometer.observation.*;
import org.springframework.stereotype.Service;

@Service
public class PaymentService {
  private final ObservationRegistry observations;
  private final Counter success;
  private final Counter failed;

  public PaymentService(ObservationRegistry observations, MeterRegistry meters) {
    this.observations = observations;
    this.success = Counter.builder("payments.success").register(meters);
    this.failed = Counter.builder("payments.failed").register(meters);
  }

  public void process(PaymentRequest request, boolean fail, boolean slow) {
    Observation.createNotStarted("payment.process", observations).observe(() -> {
      if (slow)
        sleep();
      if (fail) {
        failed.increment();
        throw new PaymentFailedException();
      }
      success.increment();
    });
  }

  private void sleep() {
    try {
      Thread.sleep(1700);
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException(ex);
    }
  }

  public static class PaymentFailedException extends RuntimeException {
    public PaymentFailedException() {
      super("Intentional payment failure");
    }
  }
}
