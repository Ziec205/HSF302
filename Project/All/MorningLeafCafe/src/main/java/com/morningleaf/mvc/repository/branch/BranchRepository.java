package com.morningleaf.mvc.repository.branch;

import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.BranchStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BranchRepository extends JpaRepository<Branch, Integer> {

    List<Branch> findByStatusOrderByBranchNameAsc(BranchStatus status);

    List<Branch> findAllByOrderByBranchNameAsc();

    boolean existsByBranchName(String branchName);

    boolean existsByBranchNameAndBranchIdNot(String branchName, Integer branchId);

    Optional<Branch> findByManager(Account manager);

    List<Branch> findByManagerIsNullAndStatusNotOrderByBranchNameAsc(BranchStatus status);

    List<Branch> findByStatusNotOrderByBranchNameAsc(BranchStatus status);

    long countByStatus(BranchStatus status);
}
