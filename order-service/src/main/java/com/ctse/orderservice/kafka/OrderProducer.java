package com.ctse.orderservice.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
public class OrderProducer {

    private static final Logger logger = LoggerFactory.getLogger(OrderProducer.class);
    private static final String TOPIC = "order-topic";

    private final KafkaTemplate<String, String> kafkaTemplate;

    public OrderProducer(KafkaTemplate<String, String> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publishOrder(String orderId, String orderJson) {
        logger.info("Publishing OrderCreated event to topic '{}' | OrderId: {} | Payload: {}",
                TOPIC, orderId, orderJson);

        CompletableFuture<SendResult<String, String>> future =
                kafkaTemplate.send(TOPIC, orderId, orderJson);

        future.whenComplete((result, ex) -> {
            if (ex == null) {
                logger.info("✅ Event published successfully | OrderId: {} | Partition: {} | Offset: {}",
                        orderId,
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            } else {
                logger.error("❌ Failed to publish event for OrderId: {} | Error: {}",
                        orderId, ex.getMessage());
            }
        });
    }
}

