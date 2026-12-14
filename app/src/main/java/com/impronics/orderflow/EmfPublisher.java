package com.impronics.orderflow;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class EmfPublisher {

    private static final Logger logger =
            LoggerFactory.getLogger(EmfPublisher.class);

    private final MeterRegistry meterRegistry;
    private final ObjectMapper objectMapper;
    private final Path emfPath;
    private final String environment;

    private final AtomicLong previousReceived = new AtomicLong(0);
    private final AtomicLong previousProcessed = new AtomicLong(0);
    private final AtomicLong previousFailed = new AtomicLong(0);
    private final AtomicLong previousTimerCount = new AtomicLong(0);
    private final AtomicLong previousTimerNanos = new AtomicLong(0);

    public EmfPublisher(
            MeterRegistry meterRegistry,
            ObjectMapper objectMapper,
            @Value("${orderflow.emf.path:./logs/emf.log}") String emfPath,
            @Value("${orderflow.environment:development}") String environment) {

        this.meterRegistry = meterRegistry;
        this.objectMapper = objectMapper;
        this.emfPath = Path.of(emfPath);
        this.environment = environment;
    }

    @Scheduled(fixedRate = 60000)
    public void publishMetrics() {

        try {
            double received = delta(
                    previousReceived,
                    meterRegistry.counter("orderflow.orders.received").count()
            );

            double processed = delta(
                    previousProcessed,
                    meterRegistry.counter("orderflow.orders.processed").count()
            );

            double failed = delta(
                    previousFailed,
                    meterRegistry.counter("orderflow.orders.failed").count()
            );

            Timer timer = meterRegistry.timer("orderflow.order.processing");

            double timerCount = delta(
                    previousTimerCount,
                    timer.count()
            );

            double timerNanos = delta(
                    previousTimerNanos,
                    timer.totalTime(TimeUnit.NANOSECONDS)
            );

            double averageResponseTimeMs =
                    timerCount > 0
                            ? timerNanos / timerCount / 1_000_000.0
                            : 0.0;

            long timestamp = System.currentTimeMillis();

            Map<String, Object> emfEvent = Map.of(
                    "_aws", Map.of(
                            "Timestamp", timestamp,
                            "CloudWatchMetrics", List.of(
                                    Map.of(
                                            "Namespace", "OrderFlow",
                                            "Dimensions", List.of(
                                                    List.of("Application", "Environment")
                                            ),
                                            "Metrics", List.of(
                                                    Map.of("Name", "OrdersReceived",
                                                            "Unit", "Count"),
                                                    Map.of("Name", "OrdersProcessed",
                                                            "Unit", "Count"),
                                                    Map.of("Name", "OrdersFailed",
                                                            "Unit", "Count"),
                                                    Map.of("Name", "ResponseTimeMs",
                                                            "Unit", "Milliseconds")
                                            )
                                    )
                            )
                    ),
                    "Application", "OrderFlow",
                    "Environment", environment,
                    "OrdersReceived", received,
                    "OrdersProcessed", processed,
                    "OrdersFailed", failed,
                    "ResponseTimeMs", averageResponseTimeMs
            );

            Files.createDirectories(emfPath.getParent());

            String json = objectMapper.writeValueAsString(emfEvent);

            Files.writeString(
                    emfPath,
                    json + System.lineSeparator(),
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
            );

            logger.info("EMF metrics published to {}", emfPath);

        } catch (Exception exception) {
            logger.error("Unable to publish EMF metrics", exception);
        }
    }

    private double delta(AtomicLong previous, double current) {

        long currentValue = (long) current;
        long previousValue = previous.getAndSet(currentValue);

        return Math.max(0, currentValue - previousValue);
    }
}