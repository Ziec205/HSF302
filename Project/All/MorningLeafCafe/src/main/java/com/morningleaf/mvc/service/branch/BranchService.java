package com.morningleaf.mvc.service.branch;

import com.morningleaf.mvc.dto.branch.BranchCloseDTO;
import com.morningleaf.mvc.dto.branch.BranchDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import java.util.List;

/** Branches managed by the Admin (F-AD01, F-AD02, BR27). */
public interface BranchService {

    List<Branch> findAll();

    /** Branches that take new orders (status OPEN). */
    List<Branch> findOpen();

    Branch getById(Integer id);

    Branch save(Account admin, BranchDTO dto);

    /** Pause / resume new orders; orders already placed still go on. */
    void setTemporarilyClosed(Integer branchId, boolean closed);

    /**
     * BR27 - close a branch for good (soft delete, the row is never removed):
     * cancel and refund its active orders with a compensation voucher, stop its recurring plans,
     * deactivate its combos and slots, unassign the Manager, move or lock its Staff.
     */
    void closeBranch(Account admin, BranchCloseDTO dto);

    BranchDTO toDto(Branch branch);

    long countActiveOrders(Branch branch);
}
