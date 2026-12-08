package com.morningleaf.mvc.config;

import com.morningleaf.mvc.service.order.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * V11: background jobs that keep orders moving while nobody is clicking.
 * Every job catches its own exception, so one failing job never stops the others.
 */
@Component
public class ScheduledJobs {

    private static final Logger log = LoggerFactory.getLogger(ScheduledJobs.class);

    private final OrderService orderService;

    public ScheduledJobs(OrderService orderService) {
        this.orderService = orderService;
    }

    /** S4: unpaid orders past their payment deadline become EXPIRED (every minute). */
    @Scheduled(fixedDelay = 60_000, initialDelay = 30_000)
    public void expireUnpaidOrders() {
        try {
            int count = orderService.expireUnpaidOrders();
            if (count > 0) {
                log.info("[job] expireUnpaidOrders: {} order(s) expired", count);
            }
        } catch (Exception e) {
            log.error("[job] expireUnpaidOrders failed", e);
        }
    }

    /** BR30: orders not READY after promised time + grace get one compensation voucher (every minute). */
    @Scheduled(fixedDelay = 60_000, initialDelay = 45_000)
    public void compensateLateOrders() {
        try {
            int count = orderService.compensateLateOrders();
            if (count > 0) {
                log.info("[job] compensateLateOrders: {} late order(s) compensated", count);
            }
        } catch (Exception e) {
            log.error("[job] compensateLateOrders failed", e);
        }
    }
}
