package com.morningleaf.mvc.service.voucher;

import com.morningleaf.mvc.dto.voucher.request.VoucherCampaignDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.voucher.Voucher;
import com.morningleaf.mvc.entity.voucher.VoucherCampaign;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** F16: Automated voucher campaign management and daily issuance job. */
public interface VoucherCampaignService {

    List<VoucherCampaign> findAll();

    Map<Integer, Long> claimCounts();

    List<Voucher> findPersonalTemplates();

    VoucherCampaignDTO getDtoById(Integer campaignId);

    VoucherCampaign save(Account admin, VoucherCampaignDTO dto);

    void toggleActive(Integer campaignId);

    void delete(Integer campaignId);

    /** Evaluates all active campaigns for the given date and issues vouchers (at most 1 per campaign/year/customer). */
    int runDailyCampaigns(LocalDate today);
}
