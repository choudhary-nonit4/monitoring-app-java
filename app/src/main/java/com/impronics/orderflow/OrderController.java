package com.impronics.orderflow;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class OrderController {

    private final OrderService orderService;
    private final MeterRegistry meterRegistry;
    private final OrderSimulator simulator;

    public OrderController(
            OrderService orderService,
            MeterRegistry meterRegistry,
            OrderSimulator simulator) {

        this.orderService = orderService;
        this.meterRegistry = meterRegistry;
        this.simulator = simulator;
    }

    @PostMapping("/orders")
    public OrderResponse createOrder(
            @RequestParam(defaultValue = "false") boolean forceFailure) {

        return orderService.processOrder(forceFailure);
    }

    @GetMapping("/metrics")
    public Map<String, Object> getMetrics() {

        return Map.of(
                "ordersReceived",
                meterRegistry.counter("orderflow.orders.received").count(),

                "ordersProcessed",
                meterRegistry.counter("orderflow.orders.processed").count(),

                "ordersFailed",
                meterRegistry.counter("orderflow.orders.failed").count(),

                "processingTime",
                meterRegistry.timer("orderflow.order.processing").mean(
                        java.util.concurrent.TimeUnit.MILLISECONDS
                )
        );
    }

    @PostMapping("/simulator/interval")
    public Map<String, Object> updateInterval(
            @RequestParam int seconds) {

        simulator.updateInterval(seconds);

        return Map.of(
                "message", "Simulator interval updated",
                "intervalSeconds", simulator.getIntervalSeconds()
        );
    }

    @PostMapping("/simulator/pause")
    public Map<String, String> pauseSimulator() {
        simulator.pause();
        return Map.of("status", "PAUSED");
    }

    @PostMapping("/simulator/resume")
    public Map<String, String> resumeSimulator() {
        simulator.resume();
        return Map.of("status", "RUNNING");
    }
}