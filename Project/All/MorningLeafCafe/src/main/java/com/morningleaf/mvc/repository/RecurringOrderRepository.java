package com.morningleaf.mvc.repository;

import com.morningleaf.mvc.entity.*;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecurringOrderRepository extends JpaRepository<RecurringOrder, Integer> {

    List<RecurringOrder> findByCustomerOrderByCreatedAtDesc(Account customer);

    List<RecurringOrder> findByActiveTrue();

    List<RecurringOrder> findByBranchAndActiveTrue(Branch branch);
}
