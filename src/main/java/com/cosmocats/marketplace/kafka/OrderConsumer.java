package com.cosmocats.marketplace.kafka;

import com.cosmocats.marketplace.domain.OrderLine;
import com.cosmocats.marketplace.service.OrderService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.apache.avro.generic.GenericRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderConsumer {
    private final OrderService orders;

    public OrderConsumer(OrderService orders) {
        this.orders = orders;
    }

    @KafkaListener(topics = "${app.kafka.order-topic}")
    public void consumeOrder(GenericRecord event) {
        List<OrderLine> lines = new ArrayList<>();
        for (Object value : (List<?>) event.get("items")) {
            GenericRecord item = (GenericRecord) value;
            lines.add(new OrderLine((Long) item.get("productId"),
                    new BigDecimal(item.get("unitPrice").toString())));
        }
        orders.createFromEvent(event.get("orderId").toString(), lines);
    }
}
