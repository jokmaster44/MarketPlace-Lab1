package com.cosmocats.marketplace.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.cosmocats.marketplace.domain.OrderLine;
import com.cosmocats.marketplace.domain.Product;
import com.cosmocats.marketplace.dto.OrderRequest;
import com.cosmocats.marketplace.kafka.OrderConsumer;
import com.cosmocats.marketplace.kafka.OrderProducer;
import com.cosmocats.marketplace.service.OrderService;
import com.cosmocats.marketplace.service.ProductService;
import io.confluent.kafka.serializers.KafkaAvroDeserializer;
import io.confluent.kafka.serializers.KafkaAvroSerializer;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.avro.generic.GenericRecord;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = OrderKafkaEmbeddedTest.TestConfig.class)
@EmbeddedKafka(topics = "order-placed", partitions = 1)
class OrderKafkaEmbeddedTest {
    @Configuration
    static class TestConfig {
    }

    @Autowired private EmbeddedKafkaBroker broker;

    // Test case: The producer writes an Avro event, and the consumer converts its items for persistence.
    @Test
    void test_orderEvent_roundTripsThroughEmbeddedKafka_whenOrderIsPlaced() throws Exception {
        String registry = "mock://order-kafka-test";
        Map<String, Object> producerProperties = new HashMap<>();
        producerProperties.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, broker.getBrokersAsString());
        producerProperties.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        producerProperties.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, KafkaAvroSerializer.class);
        producerProperties.put("schema.registry.url", registry);

        Map<String, Object> consumerProperties = new HashMap<>();
        consumerProperties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, broker.getBrokersAsString());
        consumerProperties.put(ConsumerConfig.GROUP_ID_CONFIG, "order-kafka-test");
        consumerProperties.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        consumerProperties.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, KafkaAvroDeserializer.class);
        consumerProperties.put("schema.registry.url", registry);

        ProductService products = mock(ProductService.class);
        when(products.findById(7L)).thenReturn(new Product(7L, "Cosmic milk", new BigDecimal("3.50")));
        OrderService orders = mock(OrderService.class);

        var producerFactory = new DefaultKafkaProducerFactory<String, GenericRecord>(producerProperties);
        try (var consumer = new KafkaConsumer<String, GenericRecord>(consumerProperties)) {
            KafkaTemplate<String, GenericRecord> template = new KafkaTemplate<>(producerFactory);
            OrderProducer producer = new OrderProducer(template, products, "order-placed");
            consumer.assign(List.of(new TopicPartition("order-placed", 0)));
            consumer.seekToBeginning(consumer.assignment());

            String orderId = producer.sendOrder(new OrderRequest(List.of(7L), List.of("Luna")));
            var records = consumer.poll(Duration.ofSeconds(10));
            assertEquals(1, records.count(), "One order event should arrive through Embedded Kafka");
            GenericRecord event = records.iterator().next().value();
            assertEquals(orderId, event.get("orderId").toString(), "The event should keep its order ID");
            assertEquals("3.50", event.get("total").toString(), "The event should keep the product price");
            assertEquals("Luna", ((List<?>) event.get("catNames")).getFirst().toString(),
                    "The event should include the cat name");

            new OrderConsumer(orders).consumeOrder(event);
            @SuppressWarnings("unchecked")
            ArgumentCaptor<List<OrderLine>> lines = ArgumentCaptor.forClass(List.class);
            verify(orders).createFromEvent(org.mockito.ArgumentMatchers.eq(orderId), lines.capture());
            assertEquals(List.of(new OrderLine(7L, new BigDecimal("3.50"))), lines.getValue(),
                    "The consumer should pass the order item to the database service");
            assertNotNull(event.getSchema(), "The Kafka value should be an Avro record");
            assertTrue(event.getSchema().getName().equals("OrderPlaced"),
                    "The expected Avro schema should be used");
        } finally {
            producerFactory.destroy();
        }
    }
}
