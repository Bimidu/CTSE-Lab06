package com.ctse.inventoryservice.kafka;

import com.ctse.inventoryservice.model.Order;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class InventoryConsumer {

    private static final Logger logger = LoggerFactory.getLogger(InventoryConsumer.class);

    private final ObjectMapper objectMapper = new ObjectMapper();

    // In-memory inventory store (for demo purposes)
    private final Map<String, Integer> stockLevels = new ConcurrentHashMap<>(Map.of(
            "Laptop", 50,
            "Phone", 100,
            "Tablet", 75,
            "Monitor", 30
    ));

    /**
     * Listens to 'order-topic' and processes OrderCreated events.
     * Updates the in-memory stock levels accordingly.
     */
    @KafkaListener(topics = "order-topic", groupId = "inventory-group")
    public void consumeOrderEvent(String orderJson) {
        logger.info("📥 [Inventory Service] Received OrderCreated event: {}", orderJson);

        try {
            Order order = objectMapper.readValue(orderJson, Order.class);

            logger.info("🔄 [Inventory Service] Processing stock update for OrderId: {} | Item: {} | Qty: {}",
                    order.getOrderId(), order.getItem(), order.getQuantity());

            // Simulate stock deduction
            stockLevels.compute(order.getItem(), (item, currentStock) -> {
                int stock = (currentStock != null) ? currentStock : 0;
                int newStock = Math.max(0, stock - order.getQuantity());
                logger.info("📦 [Inventory Service] Stock updated | Item: {} | Before: {} | After: {}",
                        item, stock, newStock);
                return newStock;
            });

            logger.info("✅ [Inventory Service] Inventory updated successfully for OrderId: {}",
                    order.getOrderId());

        } catch (JsonProcessingException e) {
            logger.error("❌ [Inventory Service] Failed to parse order event: {} | Error: {}",
                    orderJson, e.getMessage());
        }
    }
}

