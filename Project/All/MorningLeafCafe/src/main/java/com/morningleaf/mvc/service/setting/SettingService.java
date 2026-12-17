package com.morningleaf.mvc.service.setting;

import com.morningleaf.mvc.dto.setting.request.BusinessSettingsDTO;
import com.morningleaf.mvc.entity.account.Account;

import java.time.LocalDateTime;

public interface SettingService {

    String FULL_PREPAY_MAX_ITEMS = "order.full-prepay-max-items";
    String DEPOSIT_PERCENT = "order.bulk-deposit-percent";
    String BULK_MIN_ITEMS = "order.normal-max-items";
    String BULK_MIN_HOURS_AHEAD = "order.bulk-min-hours-ahead";
    String PAYMENT_HOLD_MINUTES = "order.payment-hold-minutes";
    String MAX_ACTIVE_ORDERS = "order.max-active-orders";
    String FREE_CANCEL_HOURS = "order.free-cancel-hours";
    String PRE_ORDER_DISCOUNT_PERCENT = "order.pre-order-discount-percent";

    
    int getInt(String key, int fallback);

    
    BusinessSettingsDTO currentBusinessSettings(BusinessSettingsDTO fallback);

    
    void updateBusinessSettings(Account admin, BusinessSettingsDTO dto);

    
    LocalDateTime lastUpdatedAt();

    
    String lastUpdatedBy();
}
