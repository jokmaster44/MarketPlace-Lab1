package com.cosmocats.marketplace.kafka;

import com.cosmocats.marketplace.domain.Product;
import com.cosmocats.marketplace.dto.OrderRequest;
import com.cosmocats.marketplace.service.ProductService;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.apache.avro.Schema;
import org.apache.avro.generic.GenericData;
import org.apache.avro.generic.GenericRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class OrderProducer {
    private final KafkaTemplate<String, GenericRecord> kafka;
    private final ProductService products;
    private final String topic;
    private final Schema schema;

    public OrderProducer(KafkaTemplate<String, GenericRecord> kafka, ProductService products,
                         @Value("${app.kafka.order-topic}") String topic) throws IOException {
        this.kafka = kafka;
        this.products = products;
        this.topic = topic;
        try (var input = new ClassPathResource("avro/order-placed.avsc").getInputStream()) {
            this.schema = new Schema.Parser().parse(input);
        }
    }

    public String sendOrder(OrderRequest request) {
        String orderId = UUID.randomUUID().toString();
        List<Product> selected = request.productIds().stream().map(products::findById).toList();
        BigDecimal total = BigDecimal.ZERO;
        Schema itemSchema = schema.getField("items").schema().getElementType();
        List<GenericRecord> items = new ArrayList<>();
        for (Product product : selected) {
            GenericRecord item = new GenericData.Record(itemSchema);
            item.put("productId", product.id());
            item.put("unitPrice", product.price().toPlainString());
            items.add(item);
            total = total.add(product.price());
        }
        GenericRecord event = new GenericData.Record(schema);
        event.put("orderId", orderId);
        event.put("catNames", request.catNames());
        event.put("items", items);
        event.put("total", total.toPlainString());

        try {
            kafka.send(topic, orderId, event).get(10, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new OrderPublishException(exception);
        } catch (ExecutionException | TimeoutException exception) {
            throw new OrderPublishException(exception);
        }
        return orderId;
    }
}
