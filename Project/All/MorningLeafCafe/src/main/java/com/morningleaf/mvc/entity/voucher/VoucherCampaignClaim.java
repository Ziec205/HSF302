package com.morningleaf.mvc.entity.voucher;

import com.morningleaf.mvc.entity.account.Account;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

/** F16: Guarantees each customer receives at most 1 voucher per campaign per calendar year. */
@Entity
@Table(name = "voucher_campaign_claims",
        uniqueConstraints = @UniqueConstraint(name = "UQ_campaign_customer_year",
                columnNames = {"campaign_id", "customer_id", "event_year"}))
public class VoucherCampaignClaim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "claim_id")
    private Integer claimId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "campaign_id", nullable = false)
    private VoucherCampaign campaign;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Account customer;

    @Column(name = "event_year", nullable = false)
    private int eventYear;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_voucher_id")
    private CustomerVoucher customerVoucher;

    @Column(name = "claimed_at", nullable = false)
    private LocalDateTime claimedAt = LocalDateTime.now();

    public Integer getClaimId() {
        return claimId;
    }

    public void setClaimId(Integer claimId) {
        this.claimId = claimId;
    }

    public VoucherCampaign getCampaign() {
        return campaign;
    }

    public void setCampaign(VoucherCampaign campaign) {
        this.campaign = campaign;
    }

    public Account getCustomer() {
        return customer;
    }

    public void setCustomer(Account customer) {
        this.customer = customer;
    }

    public int getEventYear() {
        return eventYear;
    }

    public void setEventYear(int eventYear) {
        this.eventYear = eventYear;
    }

    public CustomerVoucher getCustomerVoucher() {
        return customerVoucher;
    }

    public void setCustomerVoucher(CustomerVoucher customerVoucher) {
        this.customerVoucher = customerVoucher;
    }

    public LocalDateTime getClaimedAt() {
        return claimedAt;
    }

    public void setClaimedAt(LocalDateTime claimedAt) {
        this.claimedAt = claimedAt;
    }
}
