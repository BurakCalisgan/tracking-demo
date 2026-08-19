package com.example.tracking.order.domain.repository;
import com.example.tracking.order.domain.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
public interface OrderRepository extends JpaRepository<Order, Long> { }
