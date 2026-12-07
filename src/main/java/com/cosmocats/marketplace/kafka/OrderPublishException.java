package com.cosmocats.marketplace.kafka;

public class OrderPublishException extends RuntimeException {
    public OrderPublishException(Throwable cause) {
        super("Could not publish the order event", cause);
    }
}
