package com.impronics.orderflow;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class OrderService {

    private static final Logger logger =
            LoggerFactory.getLogger(OrderService.class);

    private final MeterRegistry meterRegistry;

    public OrderService(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public OrderResponse processOrder(boolean forceFailure) {

        String orderId = UUID.randomUUID().toString();
        long startTime = System.nanoTime();

        meterRegistry.counter("orderflow.orders.received").increment();

        try {
            // Simulate variable processing time.
            long processingDelay = ThreadLocalRandom.current()
                    .nextLong(50, 301);

            Thread.sleep(processingDelay);

            boolean failed = forceFailure ||
                    ThreadLocalRandom.current().nextInt(100) < 5;

            long responseTimeMs =
                    (System.nanoTime() - startTime) / 1_000_000;

            if (failed) {
                meterRegistry.counter("orderflow.orders.failed").increment();

                logger.warn(
                        "Order processing failed orderId={} responseTimeMs={}",
                        orderId, responseTimeMs
                );

                return new OrderResponse(
                        orderId,
                        "FAILED",
                        responseTimeMs,
                        "Simulated order processing failure"
                );
            }

            meterRegistry.counter("orderflow.orders.processed").increment();

            logger.info(
                    "Order processed successfully orderId={} responseTimeMs={}",
                    orderId, responseTimeMs
            );

            return new OrderResponse(
                    orderId,
                    "PROCESSED",
                    responseTimeMs,
                    "Order processed successfully"
            );

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            logger.error("Order processing interrupted orderId={}", orderId);

            throw new IllegalStateException(
                    "Order processing was interrupted", exception
            );

        } finally {
            Timer.builder("orderflow.order.processing")
                    .description("Order processing duration")
                    .register(meterRegistry)
                    .record(System.nanoTime() - startTime,
                            java.util.concurrent.TimeUnit.NANOSECONDS);
        }
    }
}