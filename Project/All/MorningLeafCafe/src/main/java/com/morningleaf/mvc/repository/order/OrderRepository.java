package com.morningleaf.mvc.repository.order;

import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.PickupSlot;
import com.morningleaf.mvc.entity.menu.Dish;
import com.morningleaf.mvc.entity.order.Order;
import com.morningleaf.mvc.entity.order.OrderPaymentStatus;
import com.morningleaf.mvc.entity.order.OrderStatus;
import com.morningleaf.mvc.entity.order.OrderType;
import com.morningleaf.mvc.entity.order.RecurringOrder;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Integer> {

    List<Order> findByCustomerOrderByOrderDateDesc(Account customer);

    long countByCustomerAndStatusIn(Account customer, Collection<OrderStatus> statuses);

    List<Order> findByBranchAndPickupDateOrderBySlotStartTimeAscOrderIdAsc(Branch branch, LocalDate pickupDate);

    /** [pickup day, number of orders] from this day on, soonest first (the days shown on the kitchen board). */
    @Query("select o.pickupDate, count(o) from Order o where o.branch = :branch and o.pickupDate >= :from "
            + "and o.status in :statuses group by o.pickupDate order by o.pickupDate")
    List<Object[]> countByPickupDateFrom(@Param("branch") Branch branch, @Param("from") LocalDate from,
                                         @Param("statuses") Collection<OrderStatus> statuses);

    List<Order> findByBranchAndOrderTypeAndStatusOrderByPickupDateAsc(Branch branch, OrderType type, OrderStatus status);

    List<Order> findByOrderTypeAndStatusOrderByPickupDateAsc(OrderType type, OrderStatus status);

    List<Order> findByBranchOrderByOrderDateDesc(Branch branch);

    List<Order> findAllByOrderByOrderDateDesc();

    boolean existsBySlot(PickupSlot slot);

    boolean existsByBranch(Branch branch);

    
    List<Order> findByBranchAndStatusIn(Branch branch, Collection<OrderStatus> statuses);

    
    @Query("select o from Order o where o.promisedAt < :limit and o.lateCompensated = false and o.readyAt is null "
            + "and o.status in (com.morningleaf.mvc.entity.order.OrderStatus.CONFIRMED, com.morningleaf.mvc.entity.order.OrderStatus.PREPARING)")
    List<Order> findLateNotCompensated(@Param("limit") LocalDateTime limit);

    List<Order> findByPaymentStatusOrderByCancelledAtAsc(OrderPaymentStatus paymentStatus);

    boolean existsByRecurringOrderAndPickupDate(RecurringOrder recurringOrder, LocalDate pickupDate);

    long countByBranchAndStatusIn(Branch branch, Collection<OrderStatus> statuses);

    
    @Query("select o from Order o where o.paymentDeadline < :now and o.paymentStatus = com.morningleaf.mvc.entity.order.OrderPaymentStatus.UNPAID "
            + "and o.status in (com.morningleaf.mvc.entity.order.OrderStatus.PENDING, com.morningleaf.mvc.entity.order.OrderStatus.AWAITING_APPROVAL)")
    List<Order> findExpiredUnpaid(@Param("now") LocalDateTime now);

    
    @Query("select count(o) from Order o where o.slot = :slot and o.pickupDate = :day and o.status in :statuses")
    long countOrdersInSlot(@Param("slot") PickupSlot slot, @Param("day") LocalDate day, @Param("statuses") Collection<OrderStatus> statuses);

    @Query("select coalesce(sum(o.totalQuantity), 0) from Order o where o.slot = :slot and o.pickupDate = :day and o.status in :statuses")
    long sumItemsInSlot(@Param("slot") PickupSlot slot, @Param("day") LocalDate day, @Param("statuses") Collection<OrderStatus> statuses);

    
    @Query("select coalesce(sum(od.quantity), 0) from OrderDish od where od.dish = :dish and od.order.branch = :branch "
            + "and od.order.pickupDate = :day and od.order.status in :statuses")
    long sumDishOrdered(@Param("dish") Dish dish, @Param("branch") Branch branch, @Param("day") LocalDate day,
                        @Param("statuses") Collection<OrderStatus> statuses);

    @Query("select coalesce(sum(oc.quantity * cd.quantity), 0) from OrderCombo oc join oc.combo.items cd where cd.dish = :dish "
            + "and oc.order.branch = :branch and oc.order.pickupDate = :day and oc.order.status in :statuses")
    long sumDishOrderedViaCombos(@Param("dish") Dish dish, @Param("branch") Branch branch, @Param("day") LocalDate day,
                                 @Param("statuses") Collection<OrderStatus> statuses);

    
    @Query("select o.branch.branchId, count(o), coalesce(sum(case when o.status in (com.morningleaf.mvc.entity.order.OrderStatus.COMPLETED, com.morningleaf.mvc.entity.order.OrderStatus.DELIVERED) "
            + "then o.totalAmount else 0 end), 0) from Order o where o.pickupDate = :day "
            + "and o.status <> com.morningleaf.mvc.entity.order.OrderStatus.EXPIRED group by o.branch.branchId")
    List<Object[]> summaryByBranch(@Param("day") LocalDate day);

    
    @Query("select o from Order o join fetch o.branch where o.status in (com.morningleaf.mvc.entity.order.OrderStatus.COMPLETED, com.morningleaf.mvc.entity.order.OrderStatus.DELIVERED) "
            + "and o.completedAt >= :from and o.completedAt < :to")
    List<Order> findCompletedBetween(@Param("from") java.time.LocalDateTime from, @Param("to") java.time.LocalDateTime to);
}
