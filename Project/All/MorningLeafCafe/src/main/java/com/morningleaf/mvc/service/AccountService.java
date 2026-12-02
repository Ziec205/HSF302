package com.morningleaf.mvc.service;

import com.morningleaf.mvc.dto.*;
import com.morningleaf.mvc.entity.*;
import java.util.List;

/** Accounts and the role hierarchy Admin -> Manager -> Staff (Business Plan 5). */
public interface AccountService {

    Account getByUsername(String username);

    Account getById(Integer id);

    Account register(RegisterDTO dto);

    Account updateProfile(Account account, ProfileDTO dto);

    void changePassword(Account account, PasswordDTO dto);

    /** BR03: Admin creates a Branch Manager and assigns the branch (BR01). */
    Account createManager(Account admin, AccountFormDTO dto);

    /** BR03: a Manager creates Staff for their own branch. */
    Account createStaff(Account manager, AccountFormDTO dto);

    /** Lock or unlock; Admin: anyone except admins, Manager: own staff and customers (F-BM05). */
    void setLocked(Account actor, Integer accountId, boolean locked);

    List<Account> findAll();

    List<Account> findManagersWithoutBranch();

    List<Account> findStaffOfBranch(Branch branch);

    List<Account> findFlaggedCustomers();

    void checkAvailable(String username, String email, String phone, Integer exceptId);
}
