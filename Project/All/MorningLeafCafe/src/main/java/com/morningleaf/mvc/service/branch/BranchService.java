package com.morningleaf.mvc.service.branch;

import com.morningleaf.mvc.dto.branch.response.BranchCancelOrdersResult;
import com.morningleaf.mvc.dto.branch.request.BranchCloseDTO;
import com.morningleaf.mvc.dto.branch.request.BranchDTO;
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
     * BR27 - close a branch: requires TEMPORARILY_CLOSED with zero active orders; stops recurring plans,
     * deactivates combos and slots, moves transferred staff, and locks remaining branch staff/manager
     * for automatic permanent deletion after 7 days (restorable within 7 days for admin audit).
     */
    void closeBranch(Account admin, BranchCloseDTO dto);

    /**
     * Restores a CLOSED branch within 7 days of closure back to TEMPORARILY_CLOSED so Admin can
     * inspect activity logs and reopen if needed; unlocks its locked staff/manager accounts.
     */
    void restoreBranch(Account admin, Integer branchId);

    /**
     * Scheduled job: permanently deletes staff/manager accounts belonging to branches that have been
     * CLOSED for more than 7 days. Returns the number of accounts deleted or detached.
     */
    int purgeClosedBranchStaffAccounts();

    BranchDTO toDto(Branch branch);

    long countActiveOrders(Branch branch);
}
