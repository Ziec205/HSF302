package com.morningleaf.mvc.service.impl.branch;

import com.morningleaf.mvc.dto.branch.response.BranchCancelOrdersResult;
import com.morningleaf.mvc.dto.branch.request.BranchCloseDTO;
import com.morningleaf.mvc.dto.branch.request.BranchDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.BranchStatus;
import com.morningleaf.mvc.entity.account.AccountStatus;
import com.morningleaf.mvc.entity.order.Order;
import com.morningleaf.mvc.entity.order.OrderStatus;
import com.morningleaf.mvc.entity.order.RecurringOrder;
import com.morningleaf.mvc.entity.voucher.VoucherPurpose;
import com.morningleaf.mvc.entity.account.Role;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.repository.account.AccountRepository;
import com.morningleaf.mvc.repository.branch.BranchRepository;
import com.morningleaf.mvc.repository.order.OrderRepository;
import com.morningleaf.mvc.repository.order.RecurringOrderRepository;
import com.morningleaf.mvc.repository.branch.PickupSlotRepository;
import com.morningleaf.mvc.repository.menu.ComboRepository;
import com.morningleaf.mvc.repository.voucher.CustomerVoucherRepository;
import com.morningleaf.mvc.service.account.AccountService;
import com.morningleaf.mvc.service.branch.BranchService;
import com.morningleaf.mvc.service.order.OrderService;
import com.morningleaf.mvc.service.shared.EmailService;
import com.morningleaf.mvc.service.voucher.VoucherService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.time.LocalDateTime;

@Service
@Transactional(readOnly = true)
public class BranchServiceImpl implements BranchService {

    private static final Logger log = LoggerFactory.getLogger(BranchServiceImpl.class);

    private final BranchRepository branchRepository;
    private final AccountRepository accountRepository;
    private final OrderRepository orderRepository;
    private final RecurringOrderRepository recurringOrderRepository;
    private final PickupSlotRepository pickupSlotRepository;
    private final ComboRepository comboRepository;
    private final AccountService accountService;
    private final ObjectProvider<OrderService> orderServiceProvider;
    private final ObjectProvider<VoucherService> voucherServiceProvider;
    private final CustomerVoucherRepository customerVoucherRepository;
    private final EmailService emailService;
    private final PlatformTransactionManager transactionManager;

    public BranchServiceImpl(BranchRepository branchRepository, AccountRepository accountRepository,
                             OrderRepository orderRepository, RecurringOrderRepository recurringOrderRepository,
                             PickupSlotRepository pickupSlotRepository, ComboRepository comboRepository,
                             AccountService accountService, ObjectProvider<OrderService> orderServiceProvider,
                             ObjectProvider<VoucherService> voucherServiceProvider,
                             CustomerVoucherRepository customerVoucherRepository,
                             EmailService emailService,
                             PlatformTransactionManager transactionManager) {
        this.branchRepository = branchRepository;
        this.accountRepository = accountRepository;
        this.orderRepository = orderRepository;
        this.recurringOrderRepository = recurringOrderRepository;
        this.pickupSlotRepository = pickupSlotRepository;
        this.comboRepository = comboRepository;
        this.accountService = accountService;
        this.orderServiceProvider = orderServiceProvider;
        this.voucherServiceProvider = voucherServiceProvider;
        this.customerVoucherRepository = customerVoucherRepository;
        this.emailService = emailService;
        this.transactionManager = transactionManager;
    }
    @Override
    public List<Branch> findAll() {
        return branchRepository.findAllByOrderByBranchNameAsc();
    }

    @Override
    public List<Branch> findOpen() {
        return branchRepository.findByStatusOrderByBranchNameAsc(BranchStatus.OPEN);
    }

    @Override
    public Branch getById(Integer id) {
        if (id == null) {
            throw new NotFoundException("Branch not found");
        }
        return branchRepository.findById(id).orElseThrow(() -> new NotFoundException("Branch not found"));
    }

    @Override
    @Transactional
    public Branch save(Account admin, BranchDTO dto) {
        if (admin == null || admin.getRole() != Role.ADMIN || admin.getStatus() != AccountStatus.ACTIVE) {
            throw new BusinessException("Only an active admin can manage branches");
        }
        if (dto == null || dto.getBranchName() == null || dto.getBranchName().isBlank()
                || dto.getAddress() == null || dto.getAddress().isBlank()
                || dto.getOpenTime() == null || dto.getCloseTime() == null
                || !dto.getCloseTime().isAfter(dto.getOpenTime())) {
            throw new BusinessException("Branch name, address and valid opening hours are required");
        }

        Integer id = dto.getBranchId();
        Branch branch = id == null ? new Branch() : getById(id);
        if (branch.getStatus() == BranchStatus.CLOSED) {
            throw new BusinessException("A permanently closed branch cannot be edited");
        }
        boolean duplicate = id == null ? branchRepository.existsByBranchName(dto.getBranchName())
                : branchRepository.existsByBranchNameAndBranchIdNot(dto.getBranchName(), id);
        if (duplicate) {
            throw new BusinessException("Branch name already exists");
        }

        Account manager = null;
        if (dto.getManagerId() != null) {
            manager = accountRepository.findById(dto.getManagerId())
                    .orElseThrow(() -> new NotFoundException("Manager not found"));
            if (manager.getRole() != Role.MANAGER || manager.getStatus() != AccountStatus.ACTIVE) {
                throw new BusinessException("The selected account must be an active manager");
            }
            Branch assigned = branchRepository.findByManager(manager).orElse(null);
            if ((assigned != null && !Objects.equals(assigned.getBranchId(), id))
                    || (manager.getBranch() != null && !Objects.equals(manager.getBranch().getBranchId(), id))) {
                throw new BusinessException("Manager is already assigned to another branch");
            }
        }

        Account oldManager = branch.getManager();
        if (oldManager != null && (manager == null || !Objects.equals(oldManager.getAccountId(), manager.getAccountId()))) {
            oldManager.setBranch(null);
        }
        branch.setBranchName(dto.getBranchName());
        branch.setAddress(dto.getAddress());
        branch.setPhone(dto.getPhone());
        branch.setLatitude(dto.getLatitude());
        branch.setLongitude(dto.getLongitude());
        branch.setDeliveryEnabled(dto.isDeliveryEnabled());
        branch.setDeliveryRadiusKm(dto.getDeliveryRadiusKm());
        branch.setDeliveryFee(dto.getDeliveryFee());
        branch.setOpenTime(dto.getOpenTime());
        branch.setCloseTime(dto.getCloseTime());
        branch.setImageUrl(dto.getImageUrl());
        branch.setManager(manager);
        if (id == null) {
            branch.setCreatedBy(admin);
        }
        Branch saved = branchRepository.save(branch);
        if (manager != null) {
            manager.setBranch(saved);
        }
        return saved;
    }

    @Override
    @Transactional
    public void setTemporarilyClosed(Integer branchId, boolean closed) {
        Branch branch = getById(branchId);
        if (branch.getStatus() == BranchStatus.CLOSED) {
            throw new BusinessException("A permanently closed branch cannot be reopened");
        }
        branch.setStatus(closed ? BranchStatus.TEMPORARILY_CLOSED : BranchStatus.OPEN);
    }

    @Override
    @Transactional
    public BranchCancelOrdersResult cancelOpenOrdersForClose(Account admin, Integer branchId, String reason) {
        if (admin == null || admin.getRole() != Role.ADMIN || admin.getStatus() != AccountStatus.ACTIVE) {
            throw new BusinessException("Only an active admin can cancel open orders for branch closure");
        }
        if (reason == null || reason.isBlank() || reason.trim().length() > 500) {
            throw new BusinessException("A cancellation reason of up to 500 characters is required");
        }
        Branch branch = getById(branchId);
        if (branch.getStatus() == BranchStatus.CLOSED) {
            throw new BusinessException("Branch is already permanently closed");
        }
        if (branch.getStatus() != BranchStatus.TEMPORARILY_CLOSED) {
            throw new BusinessException("Pause the branch first to stop new orders before cancelling open orders");
        }

        List<Order> activeOrders = orderRepository.findByBranchAndStatusIn(branch, OrderStatus.ACTIVE);
        if (activeOrders.isEmpty()) {
            return new BranchCancelOrdersResult(0, 0);
        }

        OrderService orderService = orderServiceProvider.getIfAvailable();
        if (orderService == null || voucherServiceProvider.getIfAvailable() == null) {
            throw new BusinessException("Active orders cannot be cancelled until order and voucher services are available");
        }

        int cancelled = 0;
        String trimmedReason = reason.trim();
        String branchName = branch.getBranchName();
        List<Runnable> emailTasks = new ArrayList<>();
        for (Order order : activeOrders) {
            BigDecimal paidAmount = order.getPaidAmount();
            boolean registeredCustomer = !order.isWalkIn() && order.getCustomer() != null
                    && order.getCustomer().getEmail() != null && !order.getCustomer().getEmail().isBlank();
            String customerEmail = registeredCustomer ? order.getCustomer().getEmail() : null;
            String customerName = registeredCustomer ? order.getCustomer().getFullName() : null;
            String orderCode = order.getCode();

            orderService.cancelForBranchClose(admin, order.getOrderId(), trimmedReason);
            cancelled++;

            if (registeredCustomer) {
                boolean hasCompensationVoucher = customerVoucherRepository
                        .existsBySourceOrderAndVoucherPurpose(order, VoucherPurpose.CANCEL_COMPENSATION);
                emailTasks.add(() -> emailService.sendOrderCancelledByBranchCloseEmail(
                        customerEmail, customerName, orderCode, branchName, trimmedReason, paidAmount, hasCompensationVoucher));
            }
        }
        runAfterCommit(emailTasks);
        return new BranchCancelOrdersResult(cancelled, 0);
    }

    @Override
    @Transactional
    public void closeBranch(Account admin, BranchCloseDTO dto) {
        if (admin == null || admin.getRole() != Role.ADMIN || admin.getStatus() != AccountStatus.ACTIVE) {
            throw new BusinessException("Only an active admin can close a branch");
        }
        if (dto == null || dto.getBranchId() == null || dto.getReason() == null
                || dto.getReason().isBlank() || dto.getReason().length() > 500) {
            throw new BusinessException("Branch and a reason of up to 500 characters are required");
        }
        Branch branch = getById(dto.getBranchId());
        if (branch.getStatus() == BranchStatus.CLOSED) {
            throw new BusinessException("Branch is already permanently closed");
        }
        if (branch.getStatus() != BranchStatus.TEMPORARILY_CLOSED) {
            throw new BusinessException("Pause the branch first (Temporarily Closed) before closing permanently");
        }

        long activeOrders = orderRepository.countByBranchAndStatusIn(branch, OrderStatus.ACTIVE);
        if (activeOrders > 0) {
            throw new BusinessException("Cannot close branch while " + activeOrders
                    + " open order(s) remain. Wait for staff to complete them or cancel open orders first.");
        }

        List<Account> staff = accountRepository.findByBranchAndRoleOrderByFullNameAsc(branch, Role.STAFF);
        Map<Integer, Integer> transfers = dto.getStaffTargetBranch();
        if (transfers == null) {
            throw new BusinessException("Staff transfer choices are required");
        }
        Set<Integer> staffIds = staff.stream().map(Account::getAccountId).collect(Collectors.toSet());
        if (!staffIds.containsAll(transfers.keySet()) || transfers.containsValue(null)) {
            throw new BusinessException("Staff transfer choices must refer to staff of this branch");
        }
        Map<Integer, Branch> targetBranchesById = new HashMap<>();
        for (Integer targetId : transfers.values()) {
            Branch target = getById(targetId);
            if (Objects.equals(target.getBranchId(), branch.getBranchId()) || target.getStatus() == BranchStatus.CLOSED) {
                throw new BusinessException("Staff must be transferred to another available branch");
            }
            targetBranchesById.put(targetId, target);
        }

        List<RecurringOrder> activePlans = recurringOrderRepository.findByBranchAndActiveTrue(branch);
        Map<Integer, Account> recurringCustomers = new LinkedHashMap<>();
        Map<Integer, Integer> recurringCounts = new HashMap<>();
        for (RecurringOrder plan : activePlans) {
            plan.setActive(false);
            Account customer = plan.getCustomer();
            if (customer != null && !customer.isWalkInGuest()
                    && customer.getEmail() != null && !customer.getEmail().isBlank()) {
                recurringCustomers.putIfAbsent(customer.getAccountId(), customer);
                recurringCounts.merge(customer.getAccountId(), 1, Integer::sum);
            }
        }
        comboRepository.findByBranchAndActiveTrueOrderByComboNameAsc(branch).forEach(combo -> combo.setActive(false));
        pickupSlotRepository.findByBranchAndActiveTrueOrderByStartTimeAsc(branch).forEach(slot -> slot.setActive(false));

        String closedBranchName = branch.getBranchName();
        String closeReason = dto.getReason();
        List<Runnable> emailTasks = new ArrayList<>();

        for (Account member : staff) {
            Integer targetId = transfers.get(member.getAccountId());
            String email = member.getEmail();
            String fullName = member.getFullName();
            if (targetId == null) {
                // Lock immediately if not already locked; permanently purged after 7 days if branch is not restored.
                if (!member.isLocked()) {
                    accountService.setLocked(admin, member.getAccountId(), true);
                    if (email != null && !email.isBlank()) {
                        emailTasks.add(() -> emailService.sendStaffAccountLockedOnBranchCloseEmail(
                                email, fullName, "Nhân viên", closedBranchName, closeReason, Branch.RESTORE_WINDOW_DAYS));
                    }
                }
            } else {
                accountService.transferStaff(admin, member.getAccountId(), targetId);
                Branch target = targetBranchesById.get(targetId);
                if (email != null && !email.isBlank() && target != null) {
                    String targetName = target.getBranchName();
                    String targetAddress = target.getAddress();
                    String targetHours = target.getHoursLabel();
                    emailTasks.add(() -> emailService.sendStaffBranchTransferEmail(
                            email, fullName, closedBranchName, closeReason, targetName, targetAddress, targetHours));
                }
            }
        }
        if (branch.getManager() != null) {
            // Keep manager linked and locked during the 7-day grace window so restore recovers them;
            // after 7 days, the purge job removes or detaches remaining closed-branch accounts.
            Account manager = branch.getManager();
            if (!manager.isLocked()) {
                accountService.setLocked(admin, manager.getAccountId(), true);
                String managerEmail = manager.getEmail();
                String managerName = manager.getFullName();
                if (managerEmail != null && !managerEmail.isBlank()) {
                    emailTasks.add(() -> emailService.sendStaffAccountLockedOnBranchCloseEmail(
                            managerEmail, managerName, "Quản lý chi nhánh", closedBranchName, closeReason, Branch.RESTORE_WINDOW_DAYS));
                }
            }
        }
        for (Map.Entry<Integer, Account> entry : recurringCustomers.entrySet()) {
            Account customer = entry.getValue();
            String customerEmail = customer.getEmail();
            String customerName = customer.getFullName();
            int stoppedCount = recurringCounts.getOrDefault(entry.getKey(), 1);
            emailTasks.add(() -> emailService.sendRecurringOrderStoppedByBranchCloseEmail(
                    customerEmail, customerName, closedBranchName, closeReason, stoppedCount));
        }

        branch.setStatus(BranchStatus.CLOSED);
        branch.setClosedAt(LocalDateTime.now());
        branch.setClosedReason(closeReason);

        runAfterCommit(emailTasks);
    }

    @Override
    @Transactional
    public void restoreBranch(Account admin, Integer branchId) {
        if (admin == null || admin.getRole() != Role.ADMIN || admin.getStatus() != AccountStatus.ACTIVE) {
            throw new BusinessException("Chỉ Quản trị viên đang hoạt động mới có thể khôi phục chi nhánh");
        }
        Branch branch = getById(branchId);
        if (branch.getStatus() != BranchStatus.CLOSED) {
            throw new BusinessException("Chi nhánh này không ở trạng thái đã đóng cửa");
        }
        if (!branch.isRestorable()) {
            throw new BusinessException("Đã quá thời hạn " + Branch.RESTORE_WINDOW_DAYS
                    + " ngày kể từ khi đóng cửa, không thể khôi phục chi nhánh này.");
        }

        // Restore branch to TEMPORARILY_CLOSED (safe inspection mode; Admin can reopen manually when ready)
        branch.setStatus(BranchStatus.TEMPORARILY_CLOSED);
        branch.setClosedAt(null);
        branch.setClosedReason(null);
        branchRepository.save(branch);

        String branchName = branch.getBranchName();
        List<Runnable> emailTasks = new ArrayList<>();

        // Unlock staff and manager that were locked during the 7-day grace window
        for (Account member : accountRepository.findByBranchAndRoleOrderByFullNameAsc(branch, Role.STAFF)) {
            if (member.isLocked()) {
                member.setStatus(AccountStatus.ACTIVE);
                accountRepository.save(member);
                String email = member.getEmail();
                String fullName = member.getFullName();
                if (email != null && !email.isBlank()) {
                    emailTasks.add(() -> emailService.sendBranchRestoredAccountUnlockedEmail(
                            email, fullName, "Nhân viên", branchName));
                }
            }
        }
        if (branch.getManager() != null && branch.getManager().isLocked()) {
            Account manager = branch.getManager();
            manager.setStatus(AccountStatus.ACTIVE);
            accountRepository.save(manager);
            String managerEmail = manager.getEmail();
            String managerName = manager.getFullName();
            if (managerEmail != null && !managerEmail.isBlank()) {
                emailTasks.add(() -> emailService.sendBranchRestoredAccountUnlockedEmail(
                        managerEmail, managerName, "Quản lý chi nhánh", branchName));
            }
        }
        runAfterCommit(emailTasks);
    }

    /** Executes best-effort async email dispatches only after the database transaction commits. */
    private void runAfterCommit(List<Runnable> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    for (Runnable task : tasks) {
                        task.run();
                    }
                }
            });
        } else {
            for (Runnable task : tasks) {
                task.run();
            }
        }
    }

    @Override
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public int purgeClosedBranchStaffAccounts() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(Branch.RESTORE_WINDOW_DAYS);
        List<Branch> closedBranches = branchRepository.findByStatusOrderByBranchNameAsc(BranchStatus.CLOSED);
        int processed = 0;

        TransactionTemplate txNew = new TransactionTemplate(transactionManager);
        txNew.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        for (Branch branch : closedBranches) {
            if (branch.getClosedAt() == null || !branch.getClosedAt().isBefore(cutoff)) {
                continue;
            }
            List<Account> branchStaff = accountRepository.findByBranchAndRoleOrderByFullNameAsc(branch, Role.STAFF);
            List<Account> branchManagers = accountRepository.findByBranchAndRoleOrderByFullNameAsc(branch, Role.MANAGER);
            if (branchStaff.isEmpty() && branchManagers.isEmpty() && branch.getManager() == null) {
                continue;
            }

            // First detach branch.manager link if still set
            if (branch.getManager() != null) {
                Integer bId = branch.getBranchId();
                txNew.executeWithoutResult(status -> {
                    Branch b = branchRepository.findById(bId).orElse(null);
                    if (b != null && b.getManager() != null) {
                        b.setManager(null);
                        branchRepository.save(b);
                    }
                });
            }

            List<Integer> targetIds = new java.util.ArrayList<>();
            branchStaff.forEach(a -> targetIds.add(a.getAccountId()));
            branchManagers.forEach(a -> targetIds.add(a.getAccountId()));

            for (Integer accountId : targetIds) {
                try {
                    txNew.executeWithoutResult(status -> {
                        accountRepository.clearManagerReference(accountId);
                        accountRepository.clearCreatedByReference(accountId);
                        accountRepository.deleteById(accountId);
                        accountRepository.flush();
                    });
                    processed++;
                    log.info("[purge] Permanently deleted account #{} of closed branch #{}", accountId, branch.getBranchId());
                } catch (DataIntegrityViolationException ex) {
                    // Account has historical order/transaction references: keep locked and unlink from branch
                    txNew.executeWithoutResult(status -> {
                        accountRepository.findById(accountId).ifPresent(acc -> {
                            acc.setStatus(AccountStatus.LOCKED);
                            acc.setBranch(null);
                            acc.setManager(null);
                            accountRepository.save(acc);
                        });
                    });
                    processed++;
                    log.info("[purge] Detached & kept locked account #{} (has historical records) of closed branch #{}",
                            accountId, branch.getBranchId());
                }
            }
        }
        return processed;
    }

    @Override
    public BranchDTO toDto(Branch branch) {
        BranchDTO dto = new BranchDTO();
        dto.setBranchId(branch.getBranchId());
        dto.setBranchName(branch.getBranchName());
        dto.setAddress(branch.getAddress());
        dto.setPhone(branch.getPhone());
        dto.setLatitude(branch.getLatitude());
        dto.setLongitude(branch.getLongitude());
        dto.setDeliveryEnabled(branch.isDeliveryEnabled());
        dto.setDeliveryRadiusKm(branch.getDeliveryRadiusKm());
        dto.setDeliveryFee(branch.getDeliveryFee());
        dto.setOpenTime(branch.getOpenTime());
        dto.setCloseTime(branch.getCloseTime());
        dto.setImageUrl(branch.getImageUrl());
        dto.setManagerId(branch.getManager() == null ? null : branch.getManager().getAccountId());
        return dto;
    }

    @Override
    public long countActiveOrders(Branch branch) {
        return orderRepository.countByBranchAndStatusIn(branch, OrderStatus.ACTIVE);
    }
}
