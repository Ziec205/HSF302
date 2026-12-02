package com.morningleaf.mvc.service;

import com.morningleaf.mvc.dto.*;
import com.morningleaf.mvc.entity.*;
import java.util.List;

/** Branches managed by the Admin (F-AD01, F-AD02). */
public interface BranchService {

    List<Branch> findAll();

    List<Branch> findOpen();

    Branch getById(Integer id);

    Branch save(BranchDTO dto);

    /** BR05: a branch can only be closed when it has no open orders. */
    void setOpen(Integer branchId, boolean open);

    BranchDTO toDto(Branch branch);

    long countActiveOrders(Branch branch);
}
