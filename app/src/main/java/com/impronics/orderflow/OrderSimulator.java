package com.impronics.orderflow;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class OrderSimulator {

    private static final Logger logger =
            LoggerFactory.getLogger(OrderSimulator.class);

    private final OrderService orderService;

    private final AtomicBoolean running = new AtomicBoolean(true);
    private final AtomicInteger intervalSeconds;
    private final AtomicLong lastExecution = new AtomicLong(0);

    public OrderSimulator(
            OrderService orderService,
            @Value("${orderflow.simulator.interval-seconds:10}")
            int initialInterval) {

        this.orderService = orderService;
        this.intervalSeconds = new AtomicInteger(initialInterval);
    }

    @Scheduled(fixedDelay = 1000)
    public void generateTraffic() {

        if (!running.get()) {
            return;
        }

        long now = System.currentTimeMillis();
        long intervalMs = intervalSeconds.get() * 1000L;

        if (now - lastExecution.get() < intervalMs) {
            return;
        }

        if (lastExecution.compareAndSet(
                lastExecution.get(), now)) {

            logger.info("Simulator generating a new order");

            try {
                orderService.processOrder(false);
            } catch (Exception exception) {
                logger.error("Simulator order generation failed",
                        exception);
            }
        }
    }

    public void updateInterval(int seconds) {

        if (seconds < 1 || seconds > 300) {
            throw new IllegalArgumentException(
                    "Interval must be between 1 and 300 seconds"
            );
        }

        intervalSeconds.set(seconds);
        logger.info("Simulator interval changed to {} seconds", seconds);
    }

    public int getIntervalSeconds() {
        return intervalSeconds.get();
    }

    public void pause() {
        running.set(false);
        logger.info("Order simulator paused");
    }

    public void resume() {
        lastExecution.set(0);
        running.set(true);
        logger.info("Order simulator resumed");
    }
}