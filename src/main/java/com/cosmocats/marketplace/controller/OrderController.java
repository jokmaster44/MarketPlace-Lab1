package com.cosmocats.marketplace.controller;

import com.cosmocats.marketplace.dto.OrderAccepted;
import com.cosmocats.marketplace.dto.OrderRequest;
import com.cosmocats.marketplace.kafka.OrderProducer;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderProducer producer;

    public OrderController(OrderProducer producer) {
        this.producer = producer;
    }

    @PostMapping
    public ResponseEntity<OrderAccepted> create(@Valid @RequestBody OrderRequest request) {
        String orderId = producer.sendOrder(request);
        return ResponseEntity.accepted().body(new OrderAccepted(orderId, "queued"));
    }
}
