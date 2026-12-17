package com.morningleaf.mvc.entity.voucher;

/** F16: Who is eligible to receive vouchers from a campaign. */
public enum CampaignAudienceType {
    ALL_CUSTOMERS("Mọi khách đang hoạt động"),
    MIN_COMPLETED_ORDERS("Khách có từ N đơn hoàn thành");

    private final String label;

    CampaignAudienceType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
