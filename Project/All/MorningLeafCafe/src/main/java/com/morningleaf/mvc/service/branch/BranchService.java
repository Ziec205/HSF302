package com.morningleaf.mvc.service.branch;

import com.morningleaf.mvc.dto.branch.BranchCancelOrdersResult;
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
     * Cancels in-store open orders (including READY, excluding OUT_FOR_DELIVERY) on a paused branch,
     * requesting full refunds and issuing CANCEL_COMPENSATION vouchers so the branch can be closed.
     */
    BranchCancelOrdersResult cancelOpenOrdersForClose(Account admin, Integer branchId, String reason);

    /**
     * BR27 - close a branch for good (soft delete, the row is never removed):
     * requires the branch to be TEMPORARILY_CLOSED with zero active orders; stops recurring plans,
     * deactivates combos and slots, unassigns the Manager, moves or locks Staff.
     */
    void closeBranch(Account admin, BranchCloseDTO dto);

    BranchDTO toDto(Branch branch);

    long countActiveOrders(Branch branch);
}
