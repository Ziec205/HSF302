package com.morningleaf.mvc.repository;

import com.morningleaf.mvc.entity.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BranchMenuItemRepository extends JpaRepository<BranchMenuItem, Integer> {

    List<BranchMenuItem> findByBranchOrderByMenuItemItemNameAsc(Branch branch);

    Optional<BranchMenuItem> findByBranchAndMenuItem(Branch branch, MenuItem menuItem);

    boolean existsByMenuItem(MenuItem menuItem);
}
