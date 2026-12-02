package com.morningleaf.mvc.repository;

import com.morningleaf.mvc.entity.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BranchRepository extends JpaRepository<Branch, Integer> {

    List<Branch> findByStatusOrderByBranchNameAsc(BranchStatus status);

    List<Branch> findAllByOrderByBranchNameAsc();

    boolean existsByBranchName(String branchName);

    boolean existsByBranchNameAndBranchIdNot(String branchName, Integer branchId);

    Optional<Branch> findByManager(Account manager);
}
