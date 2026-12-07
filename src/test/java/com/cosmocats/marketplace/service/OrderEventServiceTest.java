package com.cosmocats.marketplace.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.cosmocats.marketplace.domain.OrderLine;
import com.cosmocats.marketplace.persistence.entity.OrderEntity;
import com.cosmocats.marketplace.persistence.entity.ProductEntity;
import com.cosmocats.marketplace.persistence.repository.OrderRepository;
import com.cosmocats.marketplace.persistence.repository.ProductRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class OrderEventServiceTest {
    // Test case: The order keeps the unit price from the Kafka event.
    @Test
    void test_createFromEvent_savesPurchasePrice_whenProductPriceChanges() {
        OrderRepository orders = mock(OrderRepository.class);
        ProductRepository products = mock(ProductRepository.class);
        when(products.findById(7L)).thenReturn(Optional.of(
                new ProductEntity("Cosmic milk", new BigDecimal("4.00"), null)));

        new OrderService(orders, products).createFromEvent("event-1",
                List.of(new OrderLine(7L, new BigDecimal("3.50"))));

        ArgumentCaptor<OrderEntity> saved = ArgumentCaptor.forClass(OrderEntity.class);
        verify(orders).saveAndFlush(saved.capture());
        assertEquals("event-1", saved.getValue().getEventId(), "The event ID should be stored");
        assertEquals(new BigDecimal("3.50"), saved.getValue().getTotal(),
                "The total should use the purchase-time price");
        assertEquals(new BigDecimal("3.50"), saved.getValue().getItems().getFirst().getUnitPrice(),
                "The order item should keep the event price");
    }

    // Test case: A retried Kafka event does not create a second order.
    @Test
    void test_createFromEvent_skipsSave_whenEventAlreadyExists() {
        OrderRepository orders = mock(OrderRepository.class);
        ProductRepository products = mock(ProductRepository.class);
        when(orders.existsByEventId("event-1")).thenReturn(true);

        new OrderService(orders, products).createFromEvent("event-1",
                List.of(new OrderLine(7L, new BigDecimal("3.50"))));

        verify(orders, never()).saveAndFlush(org.mockito.ArgumentMatchers.any(OrderEntity.class));
    }
}
