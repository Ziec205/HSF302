package com.morningleaf.mvc.service.setting;

import com.morningleaf.mvc.dto.setting.request.BusinessSettingsDTO;
import com.morningleaf.mvc.entity.account.Account;

import java.time.LocalDateTime;

/** Business settings stored in the database so Admin can change them while the app runs. */
public interface SettingService {

    String FULL_PREPAY_MAX_ITEMS = "order.full-prepay-max-items";
    String DEPOSIT_PERCENT = "order.bulk-deposit-percent";
    String BULK_MIN_ITEMS = "order.normal-max-items";
    String BULK_MIN_HOURS_AHEAD = "order.bulk-min-hours-ahead";
    String PAYMENT_HOLD_MINUTES = "order.payment-hold-minutes";
    String MAX_ACTIVE_ORDERS = "order.max-active-orders";
    String FREE_CANCEL_HOURS = "order.free-cancel-hours";
    String PRE_ORDER_DISCOUNT_PERCENT = "order.pre-order-discount-percent";

    /** The stored value, or the fallback (application.properties) when the key is missing or not a number. */
    int getInt(String key, int fallback);

    /** Current values for the Admin form (missing keys use the given fallbacks). */
    BusinessSettingsDTO currentBusinessSettings(BusinessSettingsDTO fallback);

    /** Saves the Admin form; takes effect for orders placed after this moment. */
    void updateBusinessSettings(Account admin, BusinessSettingsDTO dto);

    /** When the settings were last changed, or null if never. */
    LocalDateTime lastUpdatedAt();

    /** Who last changed the settings, or null if never. */
    String lastUpdatedBy();
}
