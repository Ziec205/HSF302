package com.morningleaf.mvc.service.account;

import com.morningleaf.mvc.dto.account.request.AccountFormDTO;
import com.morningleaf.mvc.dto.account.response.CustomerLookupDTO;
import com.morningleaf.mvc.dto.account.request.PasswordDTO;
import com.morningleaf.mvc.dto.account.request.ProfileDTO;
import com.morningleaf.mvc.dto.account.response.ProfileViewDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.account.Role;
import com.morningleaf.mvc.entity.branch.Branch;
import java.util.List;

/** Accounts and the role hierarchy Admin -> Manager -> Staff (Business Plan 5). */
public interface AccountService {

    Account getByUsername(String username);

    Account getById(Integer id);

    ProfileViewDTO getProfileView(String username);

    Account updateProfile(Account account, ProfileDTO dto);

    void changePassword(Account account, PasswordDTO dto);

    /** BR03: Admin creates a Branch Manager and assigns the branch (BR01). */
    Account createManager(Account admin, AccountFormDTO dto);

    /** BR03: a Manager creates Staff for their own branch. */
    /** Staff works at the manager's branch and reports to that manager (Works At, Manager creates Staff). */
    Account createStaff(Account manager, AccountFormDTO dto);

    /** Admin moves a staff to another branch; the staff then reports to that branch's manager. */
    void transferStaff(Account admin, Integer staffId, Integer newBranchId);

    /** Lock or unlock; Admin: anyone except self, Manager: own staff and customers (F-BM05). */
    void setLocked(Account actor, Integer accountId, boolean locked);

    /** Admin updates account basic info and optional new password. */
    Account adminUpdateAccount(Account admin, Integer accountId, String fullName, String email, String phone, String address, String newPassword);

    /** Admin deletes an account (except self and system walk-in account). */
    void deleteAccount(Account admin, Integer accountId);

    List<Account> findAll();

    List<Account> findManagersWithoutBranch();

    /** Branches that can still get a manager (no manager yet, not closed) - for the Create Manager form. */
    List<Branch> findBranchesWithoutManager();

    /** Admin account list: optional role filter and keyword on name / username / email / phone. */
    List<Account> search(Role role, String keyword);

    /** Branches a staff can be moved to (status not CLOSED). */
    List<Branch> findActiveBranches();

    List<Account> findStaffOfBranch(Branch branch);

    List<Account> findFlaggedCustomers();

    void checkAvailable(String username, String email, String phone, Integer exceptId);

    /** Staff counter order: search active registered customers by phone number. */
    List<CustomerLookupDTO> searchActiveCustomersByPhone(String phone);

    /** Staff counter order: returns (or lazily creates) the shared walk-in guest customer account. */
    Account getOrCreateWalkInCustomer();
}
