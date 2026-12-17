package com.morningleaf.mvc.service.voucher;

import com.morningleaf.mvc.dto.voucher.request.VoucherCampaignDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.voucher.Voucher;
import com.morningleaf.mvc.entity.voucher.VoucherCampaign;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface VoucherCampaignService {

    List<VoucherCampaign> findAll();

    Map<Integer, Long> claimCounts();

    List<Voucher> findPersonalTemplates();

    VoucherCampaignDTO getDtoById(Integer campaignId);

    VoucherCampaign save(Account admin, VoucherCampaignDTO dto);

    void toggleActive(Integer campaignId);

    void delete(Integer campaignId);

    
    int runDailyCampaigns(LocalDate today);
}
