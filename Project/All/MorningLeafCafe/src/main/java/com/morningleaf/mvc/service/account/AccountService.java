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

public interface AccountService {

    Account getByUsername(String username);

    Account getById(Integer id);

    ProfileViewDTO getProfileView(String username);

    Account updateProfile(Account account, ProfileDTO dto);

    void changePassword(Account account, PasswordDTO dto);

    
    Account createManager(Account admin, AccountFormDTO dto);

    
    
    Account createStaff(Account manager, AccountFormDTO dto);

    
    void transferStaff(Account admin, Integer staffId, Integer newBranchId);

    
    void setLocked(Account actor, Integer accountId, boolean locked);

    
    Account adminUpdateAccount(Account admin, Integer accountId, String fullName, String email, String phone, String address, String newPassword);

    
    void deleteAccount(Account admin, Integer accountId);

    List<Account> findAll();

    List<Account> findManagersWithoutBranch();

    
    List<Branch> findBranchesWithoutManager();

    
    List<Account> search(Role role, String keyword);

    
    List<Branch> findActiveBranches();

    List<Account> findStaffOfBranch(Branch branch);

    List<Account> findFlaggedCustomers();

    void checkAvailable(String username, String email, String phone, Integer exceptId);

    
    List<CustomerLookupDTO> searchActiveCustomersByPhone(String phone);

    
    Account getOrCreateWalkInCustomer();
}
