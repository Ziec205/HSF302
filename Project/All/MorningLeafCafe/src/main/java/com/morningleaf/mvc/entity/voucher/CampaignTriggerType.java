package com.morningleaf.mvc.entity.voucher;

/** F16: When an automated voucher campaign triggers. */
public enum CampaignTriggerType {
    BIRTHDAY("Sinh nhật khách hàng"),
    HOLIDAY("Ngày lễ / ngày cụ thể"),
    PROMO_RANGE("Khoảng ngày khuyến mãi");

    private final String label;

    CampaignTriggerType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
