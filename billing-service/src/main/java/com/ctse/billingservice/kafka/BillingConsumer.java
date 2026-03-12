package com.ctse.billingservice.kafka;

import com.ctse.billingservice.model.Order;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class BillingConsumer {

    private static final Logger logger = LoggerFactory.getLogger(BillingConsumer.class);

    private final ObjectMapper objectMapper = new ObjectMapper();

    // In-memory invoice store (for demo purposes)
    private final Map<String, Map<String, Object>> invoices = new ConcurrentHashMap<>();

    // Simple unit price table for demo
    private static final Map<String, Double> PRICE_TABLE = Map.of(
            "Laptop", 999.99,
            "Phone", 599.99,
            "Tablet", 399.99,
            "Monitor", 299.99
    );

    /**
     * Listens to 'order-topic' and processes OrderCreated events.
     * Generates an invoice for each order.
     */
    @KafkaListener(topics = "order-topic", groupId = "billing-group")
    public void consumeOrderEvent(String orderJson) {
        logger.info("📥 [Billing Service] Received OrderCreated event: {}", orderJson);

        try {
            Order order = objectMapper.readValue(orderJson, Order.class);

            // Generate invoice
            String invoiceId = "INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            double unitPrice = PRICE_TABLE.getOrDefault(order.getItem(), 100.0);
            double totalAmount = unitPrice * order.getQuantity();

            Map<String, Object> invoice = new HashMap<>();
            invoice.put("invoiceId", invoiceId);
            invoice.put("orderId", order.getOrderId());
            invoice.put("item", order.getItem());
            invoice.put("quantity", order.getQuantity());
            invoice.put("unitPrice", unitPrice);
            invoice.put("totalAmount", totalAmount);
            invoice.put("generatedAt", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            invoice.put("status", "GENERATED");

            invoices.put(invoiceId, invoice);

            logger.info("🧾 [Billing Service] Invoice Generated:");
            logger.info("   ╔══════════════════════════════════════════╗");
            logger.info("   ║  Invoice ID  : {}",     invoiceId);
            logger.info("   ║  Order ID    : {}",     order.getOrderId());
            logger.info("   ║  Item        : {}",     order.getItem());
            logger.info("   ║  Quantity    : {}",     order.getQuantity());
            logger.info("   ║  Unit Price  : ${}", String.format("%.2f", unitPrice));
            logger.info("   ║  Total       : ${}", String.format("%.2f", totalAmount));
            logger.info("   ╚══════════════════════════════════════════╝");

        } catch (JsonProcessingException e) {
            logger.error("❌ [Billing Service] Failed to parse order event: {} | Error: {}",
                    orderJson, e.getMessage());
        }
    }
}

