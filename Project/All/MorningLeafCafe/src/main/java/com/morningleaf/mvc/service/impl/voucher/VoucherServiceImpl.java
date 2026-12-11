package com.morningleaf.mvc.service.impl.voucher;

import com.morningleaf.mvc.dto.voucher.CheckoutVoucherDTO;
import com.morningleaf.mvc.dto.voucher.IssueVoucherDTO;
import com.morningleaf.mvc.dto.voucher.VoucherDTO;
import com.morningleaf.mvc.dto.voucher.WalletVoucherDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.account.Role;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.order.Order;
import com.morningleaf.mvc.entity.voucher.CustomerVoucher;
import com.morningleaf.mvc.entity.voucher.CustomerVoucherStatus;
import com.morningleaf.mvc.entity.voucher.DiscountType;
import com.morningleaf.mvc.entity.voucher.Voucher;
import com.morningleaf.mvc.entity.voucher.VoucherPurpose;
import com.morningleaf.mvc.entity.voucher.VoucherType;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.repository.account.AccountRepository;
import com.morningleaf.mvc.repository.branch.BranchRepository;
import com.morningleaf.mvc.repository.voucher.CustomerVoucherRepository;
import com.morningleaf.mvc.repository.voucher.VoucherRepository;
import com.morningleaf.mvc.service.voucher.VoucherService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/** F9: Voucher management, wallet, BR33 validation, BR29-BR31 automatic compensation, and expiry. */
@Service
@Transactional(readOnly = true)
public class VoucherServiceImpl implements VoucherService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final VoucherRepository voucherRepository;
    private final CustomerVoucherRepository customerVoucherRepository;
    private final AccountRepository accountRepository;
    private final BranchRepository branchRepository;

    public VoucherServiceImpl(
            VoucherRepository voucherRepository,
            CustomerVoucherRepository customerVoucherRepository,
            AccountRepository accountRepository,
            BranchRepository branchRepository) {
        this.voucherRepository = voucherRepository;
        this.customerVoucherRepository = customerVoucherRepository;
        this.accountRepository = accountRepository;
        this.branchRepository = branchRepository;
    }

    @Override
    public List<Voucher> findAll() {
        return voucherRepository.findAllByOrderByCreatedAtDesc();
    }

    @Override
    public Voucher getById(Integer id) {
        if (id == null) {
            throw new NotFoundException("Voucher not found");
        }
        return voucherRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Voucher not found"));
    }

    @Override
    @Transactional
    public Voucher save(Account admin, VoucherDTO dto) {
        if (admin == null || admin.getRole() != Role.ADMIN) {
            throw new BusinessException("Only an Admin can manage vouchers");
        }
        if (dto == null || dto.getCode() == null || dto.getCode().isBlank()) {
            throw new BusinessException("Voucher code is required");
        }
        String normalizedCode = dto.getCode().trim().toUpperCase(Locale.ROOT);
        boolean isEdit = dto.getVoucherId() != null;
        boolean codeTaken = isEdit
                ? voucherRepository.existsByCodeIgnoreCaseAndVoucherIdNot(normalizedCode, dto.getVoucherId())
                : voucherRepository.existsByCodeIgnoreCase(normalizedCode);
        if (codeTaken) {
            throw new BusinessException("Voucher code already exists: " + normalizedCode);
        }

        if (dto.getDiscountType() == null || dto.getDiscountValue() == null
                || dto.getDiscountValue().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Discount value must be greater than 0");
        }
        if (dto.getDiscountType() == DiscountType.PERCENT
                && dto.getDiscountValue().compareTo(HUNDRED) > 0) {
            throw new BusinessException("Percentage discount cannot exceed 100%");
        }
        if (dto.getMaxDiscount() != null && dto.getMaxDiscount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Max discount must be greater than 0");
        }
        if (dto.getMinOrderAmount() != null && dto.getMinOrderAmount().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("Minimum order amount cannot be negative");
        }

        if (dto.getVoucherType() == VoucherType.PUBLIC) {
            if (dto.getStartAt() == null || dto.getEndAt() == null) {
                throw new BusinessException("Public vouchers require both start date and end date");
            }
            if (!dto.getEndAt().isAfter(dto.getStartAt())) {
                throw new BusinessException("End date must be after start date");
            }
        } else if (dto.getVoucherType() == VoucherType.PERSONAL) {
            if (dto.getValidDays() == null || dto.getValidDays() < 1) {
                throw new BusinessException("Personal vouchers require valid days (at least 1)");
            }
            if (dto.getStartAt() != null && dto.getEndAt() != null && !dto.getEndAt().isAfter(dto.getStartAt())) {
                throw new BusinessException("End date must be after start date");
            }
        } else {
            throw new BusinessException("Voucher type is required");
        }

        Branch branch = null;
        if (dto.getBranchId() != null) {
            branch = branchRepository.findById(dto.getBranchId())
                    .orElseThrow(() -> new NotFoundException("Branch not found"));
        }

        Voucher voucher = isEdit ? getById(dto.getVoucherId()) : new Voucher();
        dto.applyToEntity(voucher);
        voucher.setCode(normalizedCode);
        voucher.setBranch(branch);
        if (!isEdit) {
            voucher.setCreatedBy(admin);
            voucher.setCreatedAt(LocalDateTime.now());
            voucher.setUsedCount(0);
        }
        return voucherRepository.save(voucher);
    }

    @Override
    @Transactional
    public void toggleActive(Integer voucherId) {
        Voucher voucher = getById(voucherId);
        voucher.setActive(!voucher.isActive());
        voucherRepository.save(voucher);
    }

    @Override
    public VoucherDTO toDto(Voucher voucher) {
        return VoucherDTO.toDto(voucher);
    }

    @Override
    @Transactional
    public List<CustomerVoucher> issue(Account admin, IssueVoucherDTO dto) {
        if (admin == null || admin.getRole() != Role.ADMIN) {
            throw new BusinessException("Only an Admin can issue personal vouchers");
        }
        if (dto == null || dto.getVoucherId() == null) {
            throw new BusinessException("Please choose a voucher to issue");
        }
        if (dto.getCustomerIds() == null || dto.getCustomerIds().isEmpty()) {
            throw new BusinessException("Please choose at least one customer");
        }

        Voucher voucher = getById(dto.getVoucherId());
        if (voucher.getVoucherType() != VoucherType.PERSONAL) {
            throw new BusinessException("Only PERSONAL vouchers can be issued to customers");
        }
        if (!voucher.isActive()) {
            throw new BusinessException("Cannot issue an inactive voucher");
        }
        if (voucher.getValidDays() == null || voucher.getValidDays() < 1) {
            throw new BusinessException("This personal voucher has no valid days configured");
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiresAt = now.plusDays(voucher.getValidDays());
        Set<Integer> uniqueCustomerIds = new LinkedHashSet<>(dto.getCustomerIds());
        List<CustomerVoucher> issued = new ArrayList<>();

        for (Integer customerId : uniqueCustomerIds) {
            Account customer = accountRepository.findById(customerId)
                    .orElseThrow(() -> new NotFoundException("Customer account not found"));
            if (customer.getRole() != Role.CUSTOMER) {
                throw new BusinessException("Vouchers can only be issued to CUSTOMER accounts: " + customer.getUsername());
            }
            CustomerVoucher cv = new CustomerVoucher();
            cv.setVoucher(voucher);
            cv.setCustomer(customer);
            cv.setStatus(CustomerVoucherStatus.AVAILABLE);
            cv.setIssuedAt(now);
            cv.setExpiresAt(expiresAt);
            cv.setIssuedBy(admin);
            cv.setNote(dto.getNote());
            issued.add(customerVoucherRepository.save(cv));
        }
        return issued;
    }

    @Override
    @Transactional
    public CustomerVoucher issueAutomatic(Account customer, VoucherPurpose purpose, Order sourceOrder, String note) {
        if (customer == null || customer.getRole() != Role.CUSTOMER || purpose == null) {
            return null;
        }
        // BR30 / BR31: each source order receives at most one automatic voucher per purpose.
        if (sourceOrder != null
                && customerVoucherRepository.existsBySourceOrderAndVoucherPurpose(sourceOrder, purpose)) {
            return null;
        }

        Optional<Voucher> templateOpt = voucherRepository.findFirstByPurposeAndActiveTrueOrderByCreatedAtDesc(purpose);
        if (templateOpt.isEmpty()) {
            return null;
        }
        Voucher template = templateOpt.get();
        if (template.getVoucherType() != VoucherType.PERSONAL) {
            return null;
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiresAt = template.getValidDays() != null
                ? now.plusDays(template.getValidDays())
                : template.getEndAt();

        CustomerVoucher cv = new CustomerVoucher();
        cv.setVoucher(template);
        cv.setCustomer(customer);
        cv.setStatus(CustomerVoucherStatus.AVAILABLE);
        cv.setIssuedAt(now);
        cv.setExpiresAt(expiresAt);
        cv.setSourceOrder(sourceOrder);
        cv.setIssuedBy(null);
        cv.setNote(note != null && note.length() > 255 ? note.substring(0, 255) : note);
        return customerVoucherRepository.save(cv);
    }

    @Override
    public List<CustomerVoucher> findWallet(Account customer) {
        if (customer == null) {
            return List.of();
        }
        LocalDateTime now = LocalDateTime.now();
        return customerVoucherRepository
                .findByCustomerAndStatusOrderByExpiresAtAsc(customer, CustomerVoucherStatus.AVAILABLE)
                .stream()
                .filter(cv -> cv.getExpiresAt() == null || !cv.getExpiresAt().isBefore(now))
                .toList();
    }

    @Override
    public List<WalletVoucherDTO> findWalletHistory(Account customer) {
        List<WalletVoucherDTO> wallet = new ArrayList<>();
        if (customer == null) {
            return wallet;
        }
        LocalDateTime now = LocalDateTime.now();
        for (CustomerVoucher customerVoucher : customerVoucherRepository.findByCustomerOrderByIssuedAtDesc(customer)) {
            WalletVoucherDTO dto = WalletVoucherDTO.toDto(customerVoucher, now);
            if (dto.getState() != null) {
                wallet.add(dto);
            }
        }
        return wallet;
    }

    @Override
    public List<CheckoutVoucherDTO> findAvailableForCheckout(Account customer, Branch branch, BigDecimal subTotal) {
        if (customer == null) {
            return List.of();
        }
        LocalDateTime now = LocalDateTime.now();
        BigDecimal safeSubTotal = subTotal == null ? BigDecimal.ZERO : subTotal;

        // Collect eligible/near-eligible vouchers deduplicated by voucherId (personal wallet + public promos).
        Map<Integer, CheckoutVoucherDTO> byVoucherId = new LinkedHashMap<>();

        // 1) Personal vouchers currently AVAILABLE in customer's wallet
        for (CustomerVoucher cv : findWallet(customer)) {
            Voucher v = cv.getVoucher();
            if (v == null || byVoucherId.containsKey(v.getVoucherId())) {
                continue;
            }
            if (!isUsableForCustomerAndBranch(v, customer, branch, now)) {
                continue;
            }
            byVoucherId.put(v.getVoucherId(), buildCheckoutVoucher(v, cv.getExpiresAt(), safeSubTotal));
        }

        // 2) Active PUBLIC vouchers applicable to this branch & customer
        for (Voucher v : voucherRepository.findAllByOrderByCreatedAtDesc()) {
            if (v.getVoucherType() != VoucherType.PUBLIC || byVoucherId.containsKey(v.getVoucherId())) {
                continue;
            }
            if (!isUsableForCustomerAndBranch(v, customer, branch, now)) {
                continue;
            }
            byVoucherId.put(v.getVoucherId(), buildCheckoutVoucher(v, v.getEndAt(), safeSubTotal));
        }

        return byVoucherId.values().stream()
                .sorted((a, b) -> {
                    int eligCmp = Boolean.compare(b.isEligible(), a.isEligible());
                    if (eligCmp != 0) {
                        return eligCmp;
                    }
                    int discCmp = b.getEstimatedDiscount().compareTo(a.getEstimatedDiscount());
                    if (discCmp != 0) {
                        return discCmp;
                    }
                    if (a.getExpiresAt() == null && b.getExpiresAt() == null) {
                        return 0;
                    }
                    if (a.getExpiresAt() == null) {
                        return 1;
                    }
                    if (b.getExpiresAt() == null) {
                        return -1;
                    }
                    return a.getExpiresAt().compareTo(b.getExpiresAt());
                })
                .toList();
    }

    private boolean isUsableForCustomerAndBranch(Voucher v, Account customer, Branch branch, LocalDateTime now) {
        if (!v.isActive()) {
            return false;
        }
        if (v.getStartAt() != null && now.isBefore(v.getStartAt())) {
            return false;
        }
        if (v.getEndAt() != null && now.isAfter(v.getEndAt())) {
            return false;
        }
        if (v.getBranch() != null
                && (branch == null || !Objects.equals(branch.getBranchId(), v.getBranch().getBranchId()))) {
            return false;
        }
        if (v.getUsageLimit() != null && v.getUsedCount() >= v.getUsageLimit()) {
            return false;
        }
        long customerUses = voucherRepository.countUsesByCustomer(v, customer);
        return customerUses < v.getPerCustomerLimit();
    }

    private CheckoutVoucherDTO buildCheckoutVoucher(Voucher v, LocalDateTime expiresAt, BigDecimal subTotal) {
        BigDecimal minOrder = v.getMinOrderAmount() == null ? BigDecimal.ZERO : v.getMinOrderAmount();
        boolean eligible = subTotal.compareTo(minOrder) >= 0;
        BigDecimal amountShort = eligible ? BigDecimal.ZERO : minOrder.subtract(subTotal);
        BigDecimal estimated = eligible ? discountFor(v, subTotal) : BigDecimal.ZERO;
        return CheckoutVoucherDTO.of(v, expiresAt, estimated, eligible, amountShort);
    }

    @Override
    public Voucher validate(Account customer, String code, Branch branch, BigDecimal subTotal) {
        if (code == null || code.isBlank()) {
            throw new BusinessException("Please enter a voucher code");
        }
        if (customer == null) {
            throw new BusinessException("Please sign in to apply a voucher");
        }
        Voucher voucher = voucherRepository.findByCodeIgnoreCase(code.trim())
                .orElseThrow(() -> new BusinessException("Voucher code not found: " + code.trim()));

        if (!voucher.isActive()) {
            throw new BusinessException("This voucher is no longer active");
        }

        LocalDateTime now = LocalDateTime.now();
        if (voucher.getStartAt() != null && now.isBefore(voucher.getStartAt())) {
            throw new BusinessException("This voucher is not valid yet");
        }
        if (voucher.getEndAt() != null && now.isAfter(voucher.getEndAt())) {
            throw new BusinessException("This voucher has expired");
        }

        if (voucher.getBranch() != null) {
            if (branch == null || !Objects.equals(branch.getBranchId(), voucher.getBranch().getBranchId())) {
                throw new BusinessException("This voucher is only valid at " + voucher.getBranch().getBranchName());
            }
        }

        BigDecimal safeSubTotal = subTotal == null ? BigDecimal.ZERO : subTotal;
        BigDecimal minOrder = voucher.getMinOrderAmount() == null ? BigDecimal.ZERO : voucher.getMinOrderAmount();
        if (safeSubTotal.compareTo(minOrder) < 0) {
            throw new BusinessException("Order subtotal does not meet the minimum amount for this voucher");
        }

        if (voucher.getUsageLimit() != null && voucher.getUsedCount() >= voucher.getUsageLimit()) {
            throw new BusinessException("This voucher has reached its usage limit");
        }

        long customerUses = voucherRepository.countUsesByCustomer(voucher, customer);
        if (customerUses >= voucher.getPerCustomerLimit()) {
            throw new BusinessException("You have already used this voucher the maximum number of times");
        }

        if (voucher.getVoucherType() == VoucherType.PERSONAL) {
            boolean hasAvailable = findAvailablePersonalEntry(customer, voucher, now).isPresent();
            if (!hasAvailable) {
                throw new BusinessException("This personal voucher is not available in your wallet or has expired");
            }
        }

        return voucher;
    }

    @Override
    public BigDecimal discountFor(Voucher voucher, BigDecimal subTotal) {
        if (voucher == null || subTotal == null || subTotal.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal discount;
        if (voucher.getDiscountType() == DiscountType.PERCENT) {
            discount = subTotal.multiply(voucher.getDiscountValue())
                    .divide(HUNDRED, 2, RoundingMode.HALF_UP);
            if (voucher.getMaxDiscount() != null && discount.compareTo(voucher.getMaxDiscount()) > 0) {
                discount = voucher.getMaxDiscount();
            }
        } else {
            discount = voucher.getDiscountValue();
        }
        if (discount.compareTo(subTotal) > 0) {
            discount = subTotal;
        }
        return discount.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : discount;
    }

    @Override
    @Transactional
    public void markUsed(Voucher voucher, Account customer, Order order) {
        if (voucher == null) {
            return;
        }
        Voucher managed = getById(voucher.getVoucherId());
        managed.setUsedCount(managed.getUsedCount() + 1);
        voucherRepository.save(managed);

        if (managed.getVoucherType() == VoucherType.PERSONAL && customer != null) {
            LocalDateTime now = LocalDateTime.now();
            CustomerVoucher cv = findAvailablePersonalEntry(customer, managed, now)
                    .orElseThrow(() -> new BusinessException("Personal voucher is no longer available in your wallet"));
            cv.setStatus(CustomerVoucherStatus.USED);
            cv.setUsedAt(now);
            cv.setUsedOrder(order);
            customerVoucherRepository.save(cv);
        }
    }

    @Override
    @Transactional
    public void release(Order order) {
        if (order == null || order.getVoucher() == null) {
            return;
        }
        Voucher managed = getById(order.getVoucher().getVoucherId());
        managed.setUsedCount(Math.max(0, managed.getUsedCount() - 1));
        voucherRepository.save(managed);

        Optional<CustomerVoucher> usedEntry = customerVoucherRepository.findByUsedOrder(order);
        if (usedEntry.isPresent()) {
            CustomerVoucher cv = usedEntry.get();
            LocalDateTime now = LocalDateTime.now();
            boolean expired = cv.getExpiresAt() != null && cv.getExpiresAt().isBefore(now);
            cv.setStatus(expired ? CustomerVoucherStatus.EXPIRED : CustomerVoucherStatus.AVAILABLE);
            cv.setUsedAt(null);
            cv.setUsedOrder(null);
            customerVoucherRepository.save(cv);
        }
    }

    @Override
    @Transactional
    public int expireVouchers() {
        LocalDateTime now = LocalDateTime.now();
        List<CustomerVoucher> expired = customerVoucherRepository
                .findByStatusAndExpiresAtBefore(CustomerVoucherStatus.AVAILABLE, now);
        for (CustomerVoucher cv : expired) {
            cv.setStatus(CustomerVoucherStatus.EXPIRED);
        }
        if (!expired.isEmpty()) {
            customerVoucherRepository.saveAll(expired);
        }
        return expired.size();
    }

    private Optional<CustomerVoucher> findAvailablePersonalEntry(Account customer, Voucher voucher, LocalDateTime now) {
        return customerVoucherRepository
                .findByCustomerAndStatusOrderByExpiresAtAsc(customer, CustomerVoucherStatus.AVAILABLE)
                .stream()
                .filter(cv -> Objects.equals(cv.getVoucher().getVoucherId(), voucher.getVoucherId()))
                .filter(cv -> cv.getExpiresAt() == null || !cv.getExpiresAt().isBefore(now))
                .findFirst();
    }
}
