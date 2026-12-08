package com.morningleaf.mvc.config;

import com.morningleaf.mvc.service.order.OrderService;
import com.morningleaf.mvc.service.order.RecurringOrderService;
import com.morningleaf.mvc.service.voucher.VoucherService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * V11: background jobs that keep orders moving while nobody is clicking.
 * Every job catches its own exception, so one failing job never stops the others.
 */
@Component
public class ScheduledJobs {

    private static final Logger log = LoggerFactory.getLogger(ScheduledJobs.class);

    private final OrderService orderService;
    private final RecurringOrderService recurringOrderService;
    private final AppSettings settings;
    /** Optional until VoucherServiceImpl (F9) is merged: the job is skipped while it is missing. */
    private final ObjectProvider<VoucherService> voucherServiceProvider;

    public ScheduledJobs(OrderService orderService, RecurringOrderService recurringOrderService,
                         AppSettings settings, ObjectProvider<VoucherService> voucherServiceProvider) {
        this.orderService = orderService;
        this.recurringOrderService = recurringOrderService;
        this.settings = settings;
        this.voucherServiceProvider = voucherServiceProvider;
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

    /** BR32: at 00:05 every day, create the orders of active weekly plans for today + N days. */
    @Scheduled(cron = "0 5 0 * * *")
    public void generateRecurringOrders() {
        LocalDate day = LocalDate.now().plusDays(settings.getRecurringGenerateDaysAhead());
        try {
            int count = recurringOrderService.generateOrdersFor(day);
            log.info("[job] generateRecurringOrders: {} order(s) created for {}", count, day);
        } catch (Exception e) {
            log.error("[job] generateRecurringOrders failed for {}", day, e);
        }
    }

    /** BR33: personal vouchers past their expiry date become EXPIRED (every hour). */
    @Scheduled(cron = "0 0 * * * *")
    public void expireVouchers() {
        VoucherService voucherService = voucherServiceProvider.getIfAvailable();
        if (voucherService == null) {
            log.debug("[job] expireVouchers skipped: VoucherService is not available yet");
            return;
        }
        try {
            int count = voucherService.expireVouchers();
            if (count > 0) {
                log.info("[job] expireVouchers: {} voucher(s) expired", count);
            }
        } catch (Exception e) {
            log.error("[job] expireVouchers failed", e);
        }
    }
}
