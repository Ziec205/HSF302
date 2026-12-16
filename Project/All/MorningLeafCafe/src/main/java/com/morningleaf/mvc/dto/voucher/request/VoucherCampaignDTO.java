package com.morningleaf.mvc.dto.voucher.request;

import com.morningleaf.mvc.entity.voucher.CampaignAudienceType;
import com.morningleaf.mvc.entity.voucher.CampaignTriggerType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

/** F16: Admin form DTO for creating/updating a voucher campaign. */
public class VoucherCampaignDTO {

    private Integer campaignId;

    @NotBlank(message = "Campaign name is required")
    @Size(max = 120, message = "Campaign name must not exceed 120 characters")
    private String campaignName;

    @NotNull(message = "Trigger type is required")
    private CampaignTriggerType triggerType = CampaignTriggerType.BIRTHDAY;

    @NotNull(message = "Audience type is required")
    private CampaignAudienceType audienceType = CampaignAudienceType.ALL_CUSTOMERS;

    @Min(value = 0, message = "Minimum completed orders cannot be negative")
    private int minCompletedOrders = 0;

    @NotNull(message = "Please choose a PERSONAL voucher template")
    private Integer voucherId;

    @Min(value = 1, message = "Valid days must be at least 1")
    @Max(value = 365, message = "Valid days must not exceed 365")
    private int validDays = 30;

    @Min(value = 1, message = "Month must be 1–12")
    @Max(value = 12, message = "Month must be 1–12")
    private Integer eventMonth;

    @Min(value = 1, message = "Day must be 1–31")
    @Max(value = 31, message = "Day must be 1–31")
    private Integer eventDay;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;

    public Integer getCampaignId() {
        return campaignId;
    }

    public void setCampaignId(Integer campaignId) {
        this.campaignId = campaignId;
    }

    public String getCampaignName() {
        return campaignName;
    }

    public void setCampaignName(String campaignName) {
        this.campaignName = campaignName == null ? null : campaignName.trim();
    }

    public CampaignTriggerType getTriggerType() {
        return triggerType;
    }

    public void setTriggerType(CampaignTriggerType triggerType) {
        this.triggerType = triggerType;
    }

    public CampaignAudienceType getAudienceType() {
        return audienceType;
    }

    public void setAudienceType(CampaignAudienceType audienceType) {
        this.audienceType = audienceType;
    }

    public int getMinCompletedOrders() {
        return minCompletedOrders;
    }

    public void setMinCompletedOrders(int minCompletedOrders) {
        this.minCompletedOrders = minCompletedOrders;
    }

    public Integer getVoucherId() {
        return voucherId;
    }

    public void setVoucherId(Integer voucherId) {
        this.voucherId = voucherId;
    }

    public int getValidDays() {
        return validDays;
    }

    public void setValidDays(int validDays) {
        this.validDays = validDays;
    }

    public Integer getEventMonth() {
        return eventMonth;
    }

    public void setEventMonth(Integer eventMonth) {
        this.eventMonth = eventMonth;
    }

    public Integer getEventDay() {
        return eventDay;
    }

    public void setEventDay(Integer eventDay) {
        this.eventDay = eventDay;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }
}
