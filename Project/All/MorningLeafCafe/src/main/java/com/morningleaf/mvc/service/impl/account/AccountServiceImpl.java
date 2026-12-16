package com.morningleaf.mvc.service.impl.account;

import com.morningleaf.mvc.config.AppSettings;
import com.morningleaf.mvc.dto.account.request.AccountFormDTO;
import com.morningleaf.mvc.dto.account.response.CustomerLookupDTO;
import com.morningleaf.mvc.dto.account.request.PasswordDTO;
import com.morningleaf.mvc.dto.account.request.ProfileDTO;
import com.morningleaf.mvc.dto.account.response.ProfileViewDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.account.AccountStatus;
import com.morningleaf.mvc.entity.account.Role;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.BranchStatus;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.repository.account.AccountRepository;
import com.morningleaf.mvc.repository.branch.BranchRepository;
import com.morningleaf.mvc.service.account.AccountService;
import java.util.List;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Accounts and the role hierarchy Admin -> Manager -> Staff (BR01-BR04, S8). */
@Service
@Transactional(readOnly = true)
public class AccountServiceImpl implements AccountService {

    /** S8: a customer with this many cancellations is also flagged for review. */
    private static final int FLAG_CANCEL_COUNT = 3;
    private static final String WALKIN_USERNAME = Account.WALK_IN_USERNAME;

    private final AccountRepository accountRepository;
    private final BranchRepository branchRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppSettings settings;

    public AccountServiceImpl(AccountRepository accountRepository, BranchRepository branchRepository,
                              PasswordEncoder passwordEncoder, AppSettings settings) {
        this.accountRepository = accountRepository;
        this.branchRepository = branchRepository;
        this.passwordEncoder = passwordEncoder;
        this.settings = settings;
    }

    @Override
    public Account getByUsername(String username) {
        return accountRepository.findWithDetailsByUsername(username)
                .orElseThrow(() -> new NotFoundException("Account not found: " + username));
    }

    @Override
    public Account getById(Integer id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Account not found"));
    }

    @Override
    public ProfileViewDTO getProfileView(String username) {
        return ProfileViewDTO.toDto(getByUsername(username));
    }

    @Override
    @Transactional
    public Account updateProfile(Account account, ProfileDTO dto) {
        Account a = getById(account.getAccountId());
        if (accountRepository.existsByEmailAndAccountIdNot(dto.getEmail(), a.getAccountId())) {
            throw new BusinessException("Email is already used by another account");
        }
        if (accountRepository.existsByPhoneAndAccountIdNot(dto.getPhone(), a.getAccountId())) {
            throw new BusinessException("Phone is already used by another account");
        }
        dto.applyToEntity(a);
        return accountRepository.save(a);
    }

    @Override
    @Transactional
    public void changePassword(Account account, PasswordDTO dto) {
        Account a = getById(account.getAccountId());
        if (!passwordEncoder.matches(dto.getCurrentPassword(), a.getPassword())) {
            throw new BusinessException("Current password is not correct");
        }
        if (!dto.getNewPassword().equals(dto.getConfirmPassword())) {
            throw new BusinessException("New passwords do not match");
        }
        a.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        accountRepository.save(a);
    }

    /** BR01, BR03: Admin creates a Manager for a branch that has no manager yet (Manages 1:1). */
    @Override
    @Transactional
    public Account createManager(Account admin, AccountFormDTO dto) {
        requireRole(admin, Role.ADMIN, "Only an Admin can create managers");
        if (dto.getBranchId() == null) {
            throw new BusinessException("Please choose the branch this manager will run");
        }
        Branch branch = branchRepository.findById(dto.getBranchId())
                .orElseThrow(() -> new NotFoundException("Branch not found"));
        if (branch.getStatus() == BranchStatus.CLOSED) {
            throw new BusinessException("Branch " + branch.getBranchName() + " is closed");
        }
        if (branch.getManager() != null) {
            throw new BusinessException("Branch " + branch.getBranchName() + " already has a manager");
        }
        checkAvailable(dto.getUsername(), dto.getEmail(), dto.getPhone(), null);
        Account m = newAccount(dto.getUsername(), dto.getPassword(), dto.getFullName(), dto.getEmail(), dto.getPhone(), Role.MANAGER);
        m.setBranch(branch);
        m.setCreatedBy(admin);
        m = accountRepository.save(m);
        branch.setManager(m);
        branchRepository.save(branch);
        return m;
    }

    /** BR03: Staff works at the manager's branch and reports to that manager. */
    @Override
    @Transactional
    public Account createStaff(Account manager, AccountFormDTO dto) {
        Account m = getById(manager.getAccountId());
        requireRole(m, Role.MANAGER, "Only a Branch Manager can create staff");
        if (m.getBranch() == null) {
            throw new BusinessException("You are not assigned to a branch yet");
        }
        checkAvailable(dto.getUsername(), dto.getEmail(), dto.getPhone(), null);
        Account s = newAccount(dto.getUsername(), dto.getPassword(), dto.getFullName(), dto.getEmail(), dto.getPhone(), Role.STAFF);
        s.setBranch(m.getBranch());
        s.setManager(m);
        s.setCreatedBy(m);
        return accountRepository.save(s);
    }

    /** BR27: Admin moves a staff; branch and supervising manager change together. */
    @Override
    @Transactional
    public void transferStaff(Account admin, Integer staffId, Integer newBranchId) {
        requireRole(admin, Role.ADMIN, "Only an Admin can transfer staff");
        Account staff = getById(staffId);
        if (staff.getRole() != Role.STAFF) {
            throw new BusinessException("Only staff accounts can be transferred");
        }
        Branch branch = branchRepository.findById(newBranchId)
                .orElseThrow(() -> new NotFoundException("Branch not found"));
        if (branch.getStatus() == BranchStatus.CLOSED) {
            throw new BusinessException("Cannot move staff to a closed branch");
        }
        if (staff.getBranch() != null && staff.getBranch().getBranchId().equals(branch.getBranchId())) {
            throw new BusinessException("The staff already works at " + branch.getBranchName());
        }
        staff.setBranch(branch);
        staff.setManager(branch.getManager());
        accountRepository.save(staff);
    }

    /** BR04, F-BM05: Admin locks anyone except himself; Manager only own staff and customers. */
    @Override
    @Transactional
    public void setLocked(Account actor, Integer accountId, boolean locked) {
        Account target = getById(accountId);
        if (target.getAccountId().equals(actor.getAccountId())) {
            throw new BusinessException("Không thể tự khóa hoặc mở khóa tài khoản đang đăng nhập");
        }
        if (actor.getRole() == Role.ADMIN) {
            if (locked && target.getRole() == Role.ADMIN && accountRepository.countByRole(Role.ADMIN) <= 1) {
                throw new BusinessException("Không thể khóa tài khoản Quản trị viên duy nhất của hệ thống");
            }
        } else if (actor.getRole() == Role.MANAGER) {
            boolean ownStaff = target.getRole() == Role.STAFF && target.getBranch() != null && actor.getBranch() != null
                    && target.getBranch().getBranchId().equals(actor.getBranch().getBranchId());
            if (!ownStaff && target.getRole() != Role.CUSTOMER) {
                throw new BusinessException("You can only lock staff of your branch or customers");
            }
        } else {
            throw new BusinessException("You are not allowed to lock accounts");
        }
        target.setStatus(locked ? AccountStatus.LOCKED : AccountStatus.ACTIVE);
        accountRepository.save(target);
    }

    @Override
    @Transactional
    public Account adminUpdateAccount(Account admin, Integer accountId, String fullName, String email,
                                      String phone, String address, String newPassword) {
        requireRole(admin, Role.ADMIN, "Chỉ Quản trị viên mới được cập nhật tài khoản");
        Account target = getById(accountId);
        String cleanName = fullName == null ? "" : fullName.trim();
        String cleanEmail = email == null ? "" : email.trim();
        String cleanPhone = phone == null || phone.isBlank() ? null : phone.trim();
        String cleanAddress = address == null || address.isBlank() ? null : address.trim();

        if (cleanName.isEmpty()) {
            throw new BusinessException("Họ và tên không được để trống");
        }
        if (cleanEmail.isEmpty()) {
            throw new BusinessException("Email không được để trống");
        }
        if (accountRepository.existsByEmailAndAccountIdNot(cleanEmail, target.getAccountId())) {
            throw new BusinessException("Email đã được sử dụng bởi tài khoản khác");
        }
        if (cleanPhone != null && accountRepository.existsByPhoneAndAccountIdNot(cleanPhone, target.getAccountId())) {
            throw new BusinessException("Số điện thoại đã được sử dụng bởi tài khoản khác");
        }

        target.setFullName(cleanName);
        target.setEmail(cleanEmail);
        target.setPhone(cleanPhone);
        target.setAddress(cleanAddress);

        if (newPassword != null && !newPassword.isBlank()) {
            if (newPassword.length() < 6) {
                throw new BusinessException("Mật khẩu mới phải có ít nhất 6 ký tự");
            }
            target.setPassword(passwordEncoder.encode(newPassword));
        }
        return accountRepository.save(target);
    }

    @Override
    @Transactional
    public void deleteAccount(Account admin, Integer accountId) {
        requireRole(admin, Role.ADMIN, "Chỉ Quản trị viên mới được xóa tài khoản");
        Account target = getById(accountId);
        if (target.getAccountId().equals(admin.getAccountId())) {
            throw new BusinessException("Không thể xóa tài khoản quản trị đang đăng nhập");
        }
        if (WALKIN_USERNAME.equalsIgnoreCase(target.getUsername())) {
            throw new BusinessException("Không thể xóa tài khoản hệ thống khách vãng lai");
        }
        if (target.getRole() == Role.ADMIN && accountRepository.countByRole(Role.ADMIN) <= 1) {
            throw new BusinessException("Không thể xóa tài khoản Quản trị viên duy nhất của hệ thống");
        }

        // Detach branch manager link if this account manages a branch
        for (Branch b : branchRepository.findAll()) {
            if (b.getManager() != null && b.getManager().getAccountId().equals(target.getAccountId())) {
                b.setManager(null);
                branchRepository.save(b);
            }
        }
        // Detach manager & createdBy self-references on other accounts
        accountRepository.clearManagerReference(target.getAccountId());
        accountRepository.clearCreatedByReference(target.getAccountId());

        accountRepository.delete(target);
        accountRepository.flush();
    }

    @Override
    public List<Account> findAll() {
        return accountRepository.findAllByOrderByRoleAscFullNameAsc();
    }

    @Override
    public List<Account> findManagersWithoutBranch() {
        return accountRepository.findByRoleAndBranchIsNullOrderByFullNameAsc(Role.MANAGER);
    }

    @Override
    public List<Branch> findBranchesWithoutManager() {
        return branchRepository.findByManagerIsNullAndStatusNotOrderByBranchNameAsc(BranchStatus.CLOSED);
    }

    @Override
    public List<Account> search(Role role, String keyword) {
        String kw = keyword == null || keyword.isBlank() ? null : "%" + keyword.trim().toLowerCase() + "%";
        return accountRepository.search(role, kw);
    }

    @Override
    public List<Branch> findActiveBranches() {
        return branchRepository.findByStatusNotOrderByBranchNameAsc(BranchStatus.CLOSED);
    }

    @Override
    public List<Account> findStaffOfBranch(Branch branch) {
        return accountRepository.findByBranchAndRoleOrderByFullNameAsc(branch, Role.STAFF);
    }

    /** S8: customers with no-shows at the prepay threshold or many cancellations. */
    @Override
    public List<Account> findFlaggedCustomers() {
        return accountRepository.findFlaggedCustomers(settings.getNoShowPrepayThreshold(), FLAG_CANCEL_COUNT);
    }

    @Override
    public void checkAvailable(String username, String email, String phone, Integer exceptId) {
        if (exceptId == null && accountRepository.existsByUsername(username)) {
            throw new BusinessException("Username already exists");
        }
        boolean emailUsed = exceptId == null ? accountRepository.existsByEmail(email)
                : accountRepository.existsByEmailAndAccountIdNot(email, exceptId);
        if (emailUsed) {
            throw new BusinessException("Email already exists");
        }
        boolean phoneUsed = exceptId == null ? accountRepository.existsByPhone(phone)
                : accountRepository.existsByPhoneAndAccountIdNot(phone, exceptId);
        if (phoneUsed) {
            throw new BusinessException("Phone already exists");
        }
    }

    @Override
    public List<CustomerLookupDTO> searchActiveCustomersByPhone(String phone) {
        String trimmed = phone == null ? "" : phone.trim();
        if (trimmed.length() < 3) {
            return List.of();
        }
        return accountRepository.searchActiveCustomersByPhone("%" + trimmed + "%", WALKIN_USERNAME).stream()
                .limit(10)
                .map(CustomerLookupDTO::toDto)
                .toList();
    }

    @Override
    @Transactional
    public Account getOrCreateWalkInCustomer() {
        return accountRepository.findByUsername(WALKIN_USERNAME).orElseGet(() -> {
            Account guest = newAccount(
                    WALKIN_USERNAME,
                    UUID.randomUUID().toString(),
                    "Walk-in Customer",
                    "walkin@morningleaf.local",
                    "0000000000",
                    Role.CUSTOMER);
            guest.setEmailVerified(true);
            return accountRepository.save(guest);
        });
    }

    private Account newAccount(String username, String rawPassword, String fullName, String email, String phone, Role role) {
        Account a = new Account();
        a.setUsername(username);
        a.setPassword(passwordEncoder.encode(rawPassword));
        a.setFullName(fullName);
        a.setEmail(email);
        a.setPhone(phone);
        a.setRole(role);
        a.setStatus(AccountStatus.ACTIVE);
        return a;
    }

    private void requireRole(Account account, Role role, String message) {
        if (account == null || account.getRole() != role) {
            throw new BusinessException(message);
        }
    }
}
