package com.morningleaf.mvc.service.branch;

import com.morningleaf.mvc.dto.branch.response.BranchCancelOrdersResult;
import com.morningleaf.mvc.dto.branch.request.BranchCloseDTO;
import com.morningleaf.mvc.dto.branch.request.BranchDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import java.util.List;

public interface BranchService {

    List<Branch> findAll();

    
    List<Branch> findOpen();

    Branch getById(Integer id);

    Branch save(Account admin, BranchDTO dto);

    
    void setTemporarilyClosed(Integer branchId, boolean closed);

    
    BranchCancelOrdersResult cancelOpenOrdersForClose(Account admin, Integer branchId, String reason);

    
    void closeBranch(Account admin, BranchCloseDTO dto);

    
    void restoreBranch(Account admin, Integer branchId);

    
    int purgeClosedBranchStaffAccounts();

    BranchDTO toDto(Branch branch);

    long countActiveOrders(Branch branch);
}
