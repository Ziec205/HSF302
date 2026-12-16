package com.morningleaf.mvc.service.impl.setting;

import com.morningleaf.mvc.dto.setting.request.BusinessSettingsDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.account.Role;
import com.morningleaf.mvc.entity.setting.SystemSetting;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.repository.setting.SystemSettingRepository;
import com.morningleaf.mvc.service.setting.SettingService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Settings are cached in memory and the cache is refreshed whenever Admin saves. */
@Service
@Transactional(readOnly = true)
public class SettingServiceImpl implements SettingService {

    private final SystemSettingRepository repository;
    private final Map<String, String> cache = new ConcurrentHashMap<>();
    private volatile boolean loaded = false;

    public SettingServiceImpl(SystemSettingRepository repository) {
        this.repository = repository;
    }

    private void loadIfNeeded() {
        if (!loaded) {
            synchronized (this) {
                if (!loaded) {
                    cache.clear();
                    repository.findAll().forEach(s -> cache.put(s.getKey(), s.getValue()));
                    loaded = true;
                }
            }
        }
    }

    @Override
    public int getInt(String key, int fallback) {
        loadIfNeeded();
        String value = cache.get(key);
        if (value == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    @Override
    public BusinessSettingsDTO currentBusinessSettings(BusinessSettingsDTO fb) {
        BusinessSettingsDTO dto = new BusinessSettingsDTO();
        dto.setFullPrepayMaxItems(getInt(FULL_PREPAY_MAX_ITEMS, fb.getFullPrepayMaxItems()));
        dto.setDepositPercent(getInt(DEPOSIT_PERCENT, fb.getDepositPercent()));
        dto.setBulkMinItems(getInt(BULK_MIN_ITEMS, fb.getBulkMinItems()));
        dto.setBulkMinHoursAhead(getInt(BULK_MIN_HOURS_AHEAD, fb.getBulkMinHoursAhead()));
        dto.setPaymentHoldMinutes(getInt(PAYMENT_HOLD_MINUTES, fb.getPaymentHoldMinutes()));
        dto.setMaxActiveOrders(getInt(MAX_ACTIVE_ORDERS, fb.getMaxActiveOrders()));
        dto.setFreeCancelHours(getInt(FREE_CANCEL_HOURS, fb.getFreeCancelHours()));
        dto.setPreOrderDiscountPercent(getInt(PRE_ORDER_DISCOUNT_PERCENT, fb.getPreOrderDiscountPercent()));
        return dto;
    }

    @Override
    @Transactional
    public void updateBusinessSettings(Account admin, BusinessSettingsDTO dto) {
        if (admin == null || admin.getRole() != Role.ADMIN) {
            throw new BusinessException("Only an Admin can change business settings");
        }
        // A deposit order must be bigger than a full-prepay order, and a bulk order bigger still.
        if (dto.getBulkMinItems() <= dto.getFullPrepayMaxItems()) {
            throw new BusinessException("The bulk order size must be larger than the full-payment item limit ("
                    + dto.getFullPrepayMaxItems() + " items)");
        }
        Map<String, Integer> values = new LinkedHashMap<>();
        values.put(FULL_PREPAY_MAX_ITEMS, dto.getFullPrepayMaxItems());
        values.put(DEPOSIT_PERCENT, dto.getDepositPercent());
        values.put(BULK_MIN_ITEMS, dto.getBulkMinItems());
        values.put(BULK_MIN_HOURS_AHEAD, dto.getBulkMinHoursAhead());
        values.put(PAYMENT_HOLD_MINUTES, dto.getPaymentHoldMinutes());
        values.put(MAX_ACTIVE_ORDERS, dto.getMaxActiveOrders());
        values.put(FREE_CANCEL_HOURS, dto.getFreeCancelHours());
        values.put(PRE_ORDER_DISCOUNT_PERCENT, dto.getPreOrderDiscountPercent());

        LocalDateTime now = LocalDateTime.now();
        values.forEach((key, value) -> {
            SystemSetting s = repository.findById(key).orElseGet(() -> {
                SystemSetting created = new SystemSetting();
                created.setKey(key);
                return created;
            });
            if (!String.valueOf(value).equals(s.getValue())) {
                s.setValue(String.valueOf(value));
                s.setUpdatedAt(now);
                s.setUpdatedBy(admin);
                repository.save(s);
            }
        });
        loaded = false; // reload on next read
    }

    @Override
    public LocalDateTime lastUpdatedAt() {
        return repository.findAll().stream()
                .filter(s -> s.getUpdatedBy() != null)
                .map(SystemSetting::getUpdatedAt)
                .max(Comparator.naturalOrder())
                .orElse(null);
    }

    @Override
    public String lastUpdatedBy() {
        return repository.findAll().stream()
                .filter(s -> s.getUpdatedBy() != null)
                .max(Comparator.comparing(SystemSetting::getUpdatedAt))
                .map(s -> s.getUpdatedBy().getFullName())
                .orElse(null);
    }
}
