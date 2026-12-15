package com.morningleaf.mvc.entity.voucher;

/** F16: When an automated voucher campaign triggers. */
public enum CampaignTriggerType {
    BIRTHDAY("Birthday (Customer DOB)"),
    HOLIDAY("Holiday / Specific Date"),
    PROMO_RANGE("Promotion Date Range");

    private final String label;

    CampaignTriggerType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
