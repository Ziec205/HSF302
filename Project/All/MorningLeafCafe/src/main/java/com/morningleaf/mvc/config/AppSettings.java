package com.morningleaf.mvc.config;

import com.morningleaf.mvc.dto.setting.request.BusinessSettingsDTO;
import com.morningleaf.mvc.service.setting.SettingService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Business thresholds (Business Plan 9.2 / 9.3), kept as settings instead of hard-coded numbers.
 * The business settings Admin edits at /admin/settings are read from the database first;
 * application.properties is the fallback (and the only source for the technical ones).
 */
@Component
public class AppSettings {

    private final ObjectProvider<SettingService> settingServiceProvider;

    public AppSettings(ObjectProvider<SettingService> settingServiceProvider) {
        this.settingServiceProvider = settingServiceProvider;
    }

    /** Admin-editable value when present, else the application.properties value. */
    private int editable(String key, int fallback) {
        SettingService service = settingServiceProvider.getIfAvailable();
        return service == null ? fallback : service.getInt(key, fallback);
    }

    /** The application.properties values, used to fill keys missing from the database. */
    public BusinessSettingsDTO fileDefaults() {
        BusinessSettingsDTO d = new BusinessSettingsDTO();
        d.setFullPrepayMaxItems(fullPrepayMaxItems);
        d.setDepositPercent(bulkDepositPercent);
        d.setBulkMinItems(normalMaxItems);
        d.setBulkMinHoursAhead(bulkMinHoursAhead);
        d.setPaymentHoldMinutes(paymentHoldMinutes);
        d.setMaxActiveOrders(maxActiveOrders);
        d.setFreeCancelHours(freeCancelHours);
        d.setPreOrderDiscountPercent(preOrderDiscountPercent);
        return d;
    }

    @Value("${app.order.pre-order-min-hours}")
    private int preOrderMinHours;

    @Value("${app.order.pre-order-discount-percent}")
    private int preOrderDiscountPercent;

    @Value("${app.order.late-grace-minutes}")
    private int lateGraceMinutes;

    @Value("${app.order.free-cancel-hours}")
    private int freeCancelHours;

    @Value("${app.order.recurring-generate-days-ahead}")
    private int recurringGenerateDaysAhead;

    @Value("${app.upload.dir}")
    private String uploadDir;

    @Value("${app.order.normal-max-items}")
    private int normalMaxItems;

    @Value("${app.order.normal-max-per-item}")
    private int normalMaxPerItem;

    @Value("${app.order.max-active-orders}")
    private int maxActiveOrders;

    @Value("${app.order.min-minutes-before-slot}")
    private int minMinutesBeforeSlot;

    @Value("${app.order.max-days-ahead}")
    private int maxDaysAhead;

    @Value("${app.order.bulk-min-hours-ahead}")
    private int bulkMinHoursAhead;

    @Value("${app.order.bulk-deposit-percent}")
    private int bulkDepositPercent;

    @Value("${app.order.full-prepay-max-items}")
    private int fullPrepayMaxItems;

    @Value("${app.order.payment-hold-minutes}")
    private int paymentHoldMinutes;

    @Value("${app.order.new-customer-cash-limit}")
    private BigDecimal newCustomerCashLimit;

    @Value("${app.order.no-show-prepay-threshold}")
    private int noShowPrepayThreshold;

    @Value("${app.order.no-show-lock-threshold}")
    private int noShowLockThreshold;

    @Value("${app.order.checkout-rate-limit}")
    private int checkoutRateLimit;

    @Value("${app.order.checkout-rate-window-minutes}")
    private int checkoutRateWindowMinutes;

    public int getNormalMaxItems() {
        return editable(SettingService.BULK_MIN_ITEMS, normalMaxItems);
    }

    public int getNormalMaxPerItem() {
        return normalMaxPerItem;
    }

    public int getMaxActiveOrders() {
        return editable(SettingService.MAX_ACTIVE_ORDERS, maxActiveOrders);
    }

    public int getMinMinutesBeforeSlot() {
        return minMinutesBeforeSlot;
    }

    public int getMaxDaysAhead() {
        return maxDaysAhead;
    }

    public int getBulkMinHoursAhead() {
        return editable(SettingService.BULK_MIN_HOURS_AHEAD, bulkMinHoursAhead);
    }

    public int getBulkDepositPercent() {
        return editable(SettingService.DEPOSIT_PERCENT, bulkDepositPercent);
    }

    /** Online orders with at most this many items are paid in full; larger ones pay a deposit. */
    public int getFullPrepayMaxItems() {
        return editable(SettingService.FULL_PREPAY_MAX_ITEMS, fullPrepayMaxItems);
    }

    /** True when an order of this size pays a deposit instead of the full amount. */
    public boolean needsDeposit(int totalQuantity) {
        return totalQuantity > getFullPrepayMaxItems();
    }

    public int getPaymentHoldMinutes() {
        return editable(SettingService.PAYMENT_HOLD_MINUTES, paymentHoldMinutes);
    }

    public BigDecimal getNewCustomerCashLimit() {
        return newCustomerCashLimit;
    }

    public int getNoShowPrepayThreshold() {
        return noShowPrepayThreshold;
    }

    public int getNoShowLockThreshold() {
        return noShowLockThreshold;
    }

    public int getCheckoutRateLimit() {
        return checkoutRateLimit;
    }

    public int getCheckoutRateWindowMinutes() {
        return checkoutRateWindowMinutes;
    }

    public int getPreOrderMinHours() {
        return preOrderMinHours;
    }

    public int getPreOrderDiscountPercent() {
        return editable(SettingService.PRE_ORDER_DISCOUNT_PERCENT, preOrderDiscountPercent);
    }

    public int getLateGraceMinutes() {
        return lateGraceMinutes;
    }

    public int getFreeCancelHours() {
        return editable(SettingService.FREE_CANCEL_HOURS, freeCancelHours);
    }

    public int getRecurringGenerateDaysAhead() {
        return recurringGenerateDaysAhead;
    }

    public String getUploadDir() {
        return uploadDir;
    }
}
