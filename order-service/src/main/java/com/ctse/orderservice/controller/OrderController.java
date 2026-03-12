package com.ctse.orderservice.controller;

import com.ctse.orderservice.kafka.OrderProducer;
import com.ctse.orderservice.model.Order;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private static final Logger logger = LoggerFactory.getLogger(OrderController.class);

    private final OrderProducer orderProducer;
    private final ObjectMapper objectMapper;

    public OrderController(OrderProducer orderProducer, ObjectMapper objectMapper) {
        this.orderProducer = orderProducer;
        this.objectMapper = objectMapper;
    }

    /**
     * POST /orders
     * Accepts an Order JSON body, saves it (in-memory for demo),
     * and publishes an OrderCreated event to Kafka.
     *
     * Example body:
     * {
     *   "orderId": "ORD-1001",
     *   "item": "Laptop",
     *   "quantity": 1
     * }
     */
    @PostMapping
    public ResponseEntity<Map<String, Object>> createOrder(@RequestBody Order order) {
        logger.info("📦 Received new order: {}", order);

        try {
            // Serialize Order to JSON string for Kafka message
            String orderJson = objectMapper.writeValueAsString(order);

            // Publish event to Kafka topic 'order-topic'
            orderProducer.publishOrder(order.getOrderId(), orderJson);

            Map<String, Object> response = new HashMap<>();
            response.put("status", "success");
            response.put("message", "Order Created & Event Published to Kafka");
            response.put("orderId", order.getOrderId());
            response.put("item", order.getItem());
            response.put("quantity", order.getQuantity());

            return ResponseEntity.ok(response);

        } catch (JsonProcessingException e) {
            logger.error("Failed to serialize order: {}", e.getMessage());
            Map<String, Object> error = new HashMap<>();
            error.put("status", "error");
            error.put("message", "Failed to process order: " + e.getMessage());
            return ResponseEntity.internalServerError().body(error);
        }
    }

    /**
     * GET /orders/health
     * Simple health check endpoint
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of(
                "service", "order-service",
                "status", "UP",
                "port", "8081"
        ));
    }
}

