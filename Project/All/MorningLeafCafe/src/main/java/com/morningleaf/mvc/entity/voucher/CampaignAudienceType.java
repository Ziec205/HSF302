package com.morningleaf.mvc.entity.voucher;

/** F16: Who is eligible to receive vouchers from a campaign. */
public enum CampaignAudienceType {
    ALL_CUSTOMERS("All Active Customers"),
    MIN_COMPLETED_ORDERS("Customers with ≥ N Completed Orders");

    private final String label;

    CampaignAudienceType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
