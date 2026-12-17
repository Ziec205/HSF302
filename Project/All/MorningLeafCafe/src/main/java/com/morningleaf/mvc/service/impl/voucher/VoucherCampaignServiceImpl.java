package com.morningleaf.mvc.service.impl.voucher;

import com.morningleaf.mvc.dto.voucher.request.VoucherCampaignDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.account.Role;
import com.morningleaf.mvc.entity.voucher.CampaignAudienceType;
import com.morningleaf.mvc.entity.voucher.CampaignTriggerType;
import com.morningleaf.mvc.entity.voucher.CustomerVoucher;
import com.morningleaf.mvc.entity.voucher.CustomerVoucherStatus;
import com.morningleaf.mvc.entity.voucher.Voucher;
import com.morningleaf.mvc.entity.voucher.VoucherCampaign;
import com.morningleaf.mvc.entity.voucher.VoucherCampaignClaim;
import com.morningleaf.mvc.entity.voucher.VoucherType;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.repository.account.AccountRepository;
import com.morningleaf.mvc.repository.voucher.CustomerVoucherRepository;
import com.morningleaf.mvc.repository.voucher.VoucherCampaignClaimRepository;
import com.morningleaf.mvc.repository.voucher.VoucherCampaignRepository;
import com.morningleaf.mvc.repository.voucher.VoucherRepository;
import com.morningleaf.mvc.service.voucher.VoucherCampaignService;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.MonthDay;
import java.time.Year;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** F16: Strategy-based automated voucher campaign service with idempotent yearly claims. */
@Service
@Transactional(readOnly = true)
public class VoucherCampaignServiceImpl implements VoucherCampaignService {

    private final VoucherCampaignRepository campaignRepository;
    private final VoucherCampaignClaimRepository claimRepository;
    private final VoucherRepository voucherRepository;
    private final CustomerVoucherRepository customerVoucherRepository;
    private final AccountRepository accountRepository;

    public VoucherCampaignServiceImpl(VoucherCampaignRepository campaignRepository,
                                      VoucherCampaignClaimRepository claimRepository,
                                      VoucherRepository voucherRepository,
                                      CustomerVoucherRepository customerVoucherRepository,
                                      AccountRepository accountRepository) {
        this.campaignRepository = campaignRepository;
        this.claimRepository = claimRepository;
        this.voucherRepository = voucherRepository;
        this.customerVoucherRepository = customerVoucherRepository;
        this.accountRepository = accountRepository;
    }

    @Override
    public List<VoucherCampaign> findAll() {
        return campaignRepository.findAllByOrderByCreatedAtDesc();
    }

    @Override
    public Map<Integer, Long> claimCounts() {
        Map<Integer, Long> counts = new LinkedHashMap<>();
        for (VoucherCampaign c : campaignRepository.findAllByOrderByCreatedAtDesc()) {
            counts.put(c.getCampaignId(), claimRepository.countByCampaign(c));
        }
        return counts;
    }

    @Override
    public List<Voucher> findPersonalTemplates() {
        return voucherRepository.findAll().stream()
                .filter(v -> v.getVoucherType() == VoucherType.PERSONAL && v.isActive())
                .toList();
    }

    @Override
    @Transactional
    public VoucherCampaign save(Account admin, VoucherCampaignDTO dto) {
        if (admin == null || admin.getRole() != Role.ADMIN) {
            throw new BusinessException("Chỉ Admin mới được quản lý chiến dịch voucher");
        }
        Voucher voucher = voucherRepository.findById(dto.getVoucherId())
                .orElseThrow(() -> new NotFoundException("Không tìm thấy mẫu voucher"));
        if (voucher.getVoucherType() != VoucherType.PERSONAL) {
            throw new BusinessException("Chiến dịch phải dùng mẫu voucher cá nhân");
        }
        if (!voucher.isActive()) {
            throw new BusinessException("Mẫu voucher được chọn đang bị tắt");
        }

        validateTriggerFields(dto);

        VoucherCampaign campaign = dto.getCampaignId() == null
                ? new VoucherCampaign()
                : campaignRepository.findById(dto.getCampaignId())
                        .orElseThrow(() -> new NotFoundException("Không tìm thấy chiến dịch voucher"));

        campaign.setCampaignName(dto.getCampaignName());
        campaign.setTriggerType(dto.getTriggerType());
        campaign.setAudienceType(dto.getAudienceType());
        campaign.setMinCompletedOrders(dto.getAudienceType() == CampaignAudienceType.MIN_COMPLETED_ORDERS
                ? Math.max(1, dto.getMinCompletedOrders())
                : 0);
        campaign.setVoucher(voucher);
        campaign.setValidDays(dto.getValidDays());

        if (dto.getTriggerType() == CampaignTriggerType.HOLIDAY) {
            campaign.setEventMonth(dto.getEventMonth());
            campaign.setEventDay(dto.getEventDay());
            campaign.setStartDate(null);
            campaign.setEndDate(null);
        } else if (dto.getTriggerType() == CampaignTriggerType.PROMO_RANGE) {
            campaign.setEventMonth(null);
            campaign.setEventDay(null);
            campaign.setStartDate(dto.getStartDate());
            campaign.setEndDate(dto.getEndDate());
        } else {
            campaign.setEventMonth(null);
            campaign.setEventDay(null);
            campaign.setStartDate(null);
            campaign.setEndDate(null);
        }

        if (campaign.getCampaignId() == null) {
            campaign.setCreatedBy(admin);
            campaign.setCreatedAt(LocalDateTime.now());
        }
        return campaignRepository.save(campaign);
    }

    @Override
    public VoucherCampaignDTO getDtoById(Integer campaignId) {
        VoucherCampaign c = campaignRepository.findById(campaignId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy chiến dịch voucher"));
        VoucherCampaignDTO dto = new VoucherCampaignDTO();
        dto.setCampaignId(c.getCampaignId());
        dto.setCampaignName(c.getCampaignName());
        dto.setTriggerType(c.getTriggerType());
        dto.setAudienceType(c.getAudienceType());
        dto.setMinCompletedOrders(c.getMinCompletedOrders());
        dto.setVoucherId(c.getVoucher() != null ? c.getVoucher().getVoucherId() : null);
        dto.setValidDays(c.getValidDays());
        dto.setEventMonth(c.getEventMonth());
        dto.setEventDay(c.getEventDay());
        dto.setStartDate(c.getStartDate());
        dto.setEndDate(c.getEndDate());
        return dto;
    }

    @Override
    @Transactional
    public void toggleActive(Integer campaignId) {
        VoucherCampaign campaign = campaignRepository.findById(campaignId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy chiến dịch voucher"));
        campaign.setActive(!campaign.isActive());
        campaignRepository.save(campaign);
    }

    @Override
    @Transactional
    public void delete(Integer campaignId) {
        VoucherCampaign campaign = campaignRepository.findById(campaignId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy chiến dịch voucher"));
        claimRepository.deleteByCampaign(campaign);
        campaignRepository.delete(campaign);
    }

    @Override
    @Transactional
    public int runDailyCampaigns(LocalDate today) {
        LocalDate day = today != null ? today : LocalDate.now();
        List<VoucherCampaign> campaigns = campaignRepository.findByActiveTrueOrderByCampaignIdAsc();
        if (campaigns.isEmpty()) {
            return 0;
        }
        List<Account> customers = accountRepository.findActiveRegisteredCustomers(Account.WALK_IN_USERNAME);
        if (customers.isEmpty()) {
            return 0;
        }

        int issuedTotal = 0;
        int eventYear = day.getYear();
        LocalDateTime now = LocalDateTime.now();

        for (VoucherCampaign campaign : campaigns) {
            if (campaign.getVoucher() == null || !campaign.getVoucher().isActive()) {
                continue;
            }
            if (!isCampaignTriggeredOn(campaign, day)) {
                continue;
            }
            for (Account customer : customers) {
                if (!matchesAudience(campaign, customer)) {
                    continue;
                }
                if (campaign.getTriggerType() == CampaignTriggerType.BIRTHDAY
                        && !isBirthdayOn(customer.getDateOfBirth(), day)) {
                    continue;
                }
                if (claimRepository.existsByCampaignAndCustomerAndEventYear(campaign, customer, eventYear)) {
                    continue;
                }

                CustomerVoucher cv = new CustomerVoucher();
                cv.setVoucher(campaign.getVoucher());
                cv.setCustomer(customer);
                cv.setIssuedAt(now);
                cv.setExpiresAt(now.plusDays(campaign.getValidDays()));
                cv.setStatus(CustomerVoucherStatus.AVAILABLE);
                cv.setNote("Campaign: " + campaign.getCampaignName());
                CustomerVoucher savedCv = customerVoucherRepository.save(cv);

                VoucherCampaignClaim claim = new VoucherCampaignClaim();
                claim.setCampaign(campaign);
                claim.setCustomer(customer);
                claim.setEventYear(eventYear);
                claim.setCustomerVoucher(savedCv);
                claim.setClaimedAt(now);
                claimRepository.save(claim);
                issuedTotal++;
            }
        }
        return issuedTotal;
    }

    private static void validateTriggerFields(VoucherCampaignDTO dto) {
        if (dto.getAudienceType() == CampaignAudienceType.MIN_COMPLETED_ORDERS && dto.getMinCompletedOrders() < 1) {
            throw new BusinessException("Số đơn hoàn thành tối thiểu phải từ 1 trở lên");
        }
        if (dto.getTriggerType() == CampaignTriggerType.HOLIDAY) {
            if (dto.getEventMonth() == null || dto.getEventDay() == null) {
                throw new BusinessException("Vui lòng nhập cả ngày và tháng cho chiến dịch ngày lễ");
            }
            try {
                MonthDay.of(dto.getEventMonth(), dto.getEventDay());
            } catch (DateTimeException ex) {
                throw new BusinessException("Ngày của chiến dịch ngày lễ không hợp lệ");
            }
        } else if (dto.getTriggerType() == CampaignTriggerType.PROMO_RANGE) {
            if (dto.getStartDate() == null || dto.getEndDate() == null) {
                throw new BusinessException("Vui lòng chọn ngày bắt đầu và kết thúc cho chiến dịch khuyến mãi");
            }
            if (dto.getEndDate().isBefore(dto.getStartDate())) {
                throw new BusinessException("Ngày kết thúc không được trước ngày bắt đầu");
            }
        }
    }

    private static boolean isCampaignTriggeredOn(VoucherCampaign campaign, LocalDate day) {
        return switch (campaign.getTriggerType()) {
            case BIRTHDAY -> true; // per-customer birthday check runs below
            case HOLIDAY -> campaign.getEventMonth() != null && campaign.getEventDay() != null
                    && day.getMonthValue() == campaign.getEventMonth()
                    && day.getDayOfMonth() == campaign.getEventDay();
            case PROMO_RANGE -> campaign.getStartDate() != null && campaign.getEndDate() != null
                    && !day.isBefore(campaign.getStartDate()) && !day.isAfter(campaign.getEndDate());
        };
    }

    private static boolean matchesAudience(VoucherCampaign campaign, Account customer) {
        if (campaign.getAudienceType() == CampaignAudienceType.MIN_COMPLETED_ORDERS) {
            return customer.getCompletedOrders() >= campaign.getMinCompletedOrders();
        }
        return true;
    }

    /** Matches customer's birthday on day; celebrates Feb 29 birthdays on Feb 28 in non-leap years. */
    private static boolean isBirthdayOn(LocalDate dob, LocalDate day) {
        if (dob == null) {
            return false;
        }
        if (dob.getMonthValue() == day.getMonthValue() && dob.getDayOfMonth() == day.getDayOfMonth()) {
            return true;
        }
        return dob.getMonthValue() == 2 && dob.getDayOfMonth() == 29
                && !Year.isLeap(day.getYear())
                && day.getMonthValue() == 2 && day.getDayOfMonth() == 28;
    }
}
