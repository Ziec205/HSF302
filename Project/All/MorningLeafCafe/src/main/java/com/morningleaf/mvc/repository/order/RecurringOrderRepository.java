package com.morningleaf.mvc.repository.order;

import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.order.RecurringOrder;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecurringOrderRepository extends JpaRepository<RecurringOrder, Integer> {

    List<RecurringOrder> findByCustomerOrderByCreatedAtDesc(Account customer);

    List<RecurringOrder> findByActiveTrue();

    List<RecurringOrder> findByBranchAndActiveTrue(Branch branch);
}
