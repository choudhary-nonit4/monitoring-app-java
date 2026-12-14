package com.impronics.orderflow;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OrderServiceTest {

    private SimpleMeterRegistry meterRegistry;
    private OrderService orderService;

    @BeforeEach
    void setUp() {
        meterRegistry = new SimpleMeterRegistry();
        orderService = new OrderService(meterRegistry);
    }

    @Test
    void shouldRecordFailedOrderAndUpdateMetrics() {

        OrderResponse response = orderService.processOrder(true);

        assertEquals("FAILED", response.status());
        assertNotNull(response.orderId());

        assertEquals(
                1.0,
                meterRegistry.counter("orderflow.orders.received").count()
        );

        assertEquals(
                1.0,
                meterRegistry.counter("orderflow.orders.failed").count()
        );

        assertEquals(
                0.0,
                meterRegistry.counter("orderflow.orders.processed").count()
        );

        assertEquals(
                1,
                meterRegistry.timer("orderflow.order.processing").count()
        );
    }
}