package com.example.tracking.order.api.controller;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/demo")
public class DemoController {
  @GetMapping("/normal") String normal() { return "normal response"; }
  @GetMapping("/slow") String slow() { sleep(2000); return "slow response"; }
  @GetMapping("/error") String error() { throw new IllegalStateException("Intentional observability demo error"); }
  @GetMapping("/random") String random() { int number = ThreadLocalRandom.current().nextInt(100); if (number < 70) return normal(); if (number < 90) return slow(); return error(); }
  private void sleep(long millis) { try { Thread.sleep(millis); } catch (InterruptedException ex) { Thread.currentThread().interrupt(); throw new IllegalStateException("Request interrupted", ex); } }
}
