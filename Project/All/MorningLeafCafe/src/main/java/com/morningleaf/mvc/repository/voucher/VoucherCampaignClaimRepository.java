package com.morningleaf.mvc.repository.voucher;

import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.voucher.VoucherCampaign;
import com.morningleaf.mvc.entity.voucher.VoucherCampaignClaim;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VoucherCampaignClaimRepository extends JpaRepository<VoucherCampaignClaim, Integer> {

    boolean existsByCampaignAndCustomerAndEventYear(VoucherCampaign campaign, Account customer, int eventYear);

    long countByCampaign(VoucherCampaign campaign);

    void deleteByCampaign(VoucherCampaign campaign);
}
