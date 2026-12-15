package com.morningleaf.mvc.repository.voucher;

import com.morningleaf.mvc.entity.voucher.VoucherCampaign;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VoucherCampaignRepository extends JpaRepository<VoucherCampaign, Integer> {

    List<VoucherCampaign> findAllByOrderByCreatedAtDesc();

    List<VoucherCampaign> findByActiveTrueOrderByCampaignIdAsc();
}
