package com.cosmocats.marketplace.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.cosmocats.marketplace.dto.OrderRequest;
import com.cosmocats.marketplace.kafka.OrderProducer;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(OrderController.class)
class OrderControllerTest {
    @Autowired private MockMvc mockMvc;
    @MockitoBean private OrderProducer producer;

    // Test case: A valid order request publishes an event and returns its ID.
    @Test
    void test_create_returnsAccepted_whenRequestIsValid() throws Exception {
        String id = UUID.randomUUID().toString();
        when(producer.sendOrder(any(OrderRequest.class))).thenReturn(id);

        var response = mockMvc.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productIds\":[7],\"catNames\":[\"Luna\"]}"))
                .andReturn().getResponse();

        assertEquals(202, response.getStatus(), "A queued order should return HTTP 202");
        assertEquals("{\"orderId\":\"" + id + "\",\"status\":\"queued\"}",
                response.getContentAsString(), "The response should contain the event ID");
    }

    // Test case: An empty product list is rejected before the producer is called.
    @Test
    void test_create_returnsBadRequest_whenProductsAreMissing() throws Exception {
        var response = mockMvc.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"productIds\":[],\"catNames\":[\"Luna\"]}"))
                .andReturn().getResponse();

        assertEquals(400, response.getStatus(), "An order needs at least one product");
        verifyNoInteractions(producer);
    }
}
