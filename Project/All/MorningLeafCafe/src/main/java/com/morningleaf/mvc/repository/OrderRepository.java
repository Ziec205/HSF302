package com.morningleaf.mvc.repository;

import com.morningleaf.mvc.entity.*;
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

    List<Order> findByBranchAndOrderTypeAndStatusOrderByPickupDateAsc(Branch branch, OrderType type, OrderStatus status);

    List<Order> findByOrderTypeAndStatusOrderByPickupDateAsc(OrderType type, OrderStatus status);

    List<Order> findByBranchOrderByOrderDateDesc(Branch branch);

    List<Order> findAllByOrderByOrderDateDesc();

    boolean existsBySlot(PickupSlot slot);

    boolean existsByBranch(Branch branch);

    long countByBranchAndStatusIn(Branch branch, Collection<OrderStatus> statuses);

    /** Orders whose payment hold time passed while still unpaid (S4). */
    @Query("select o from Order o where o.paymentDeadline < :now and o.paymentStatus = com.morningleaf.mvc.entity.OrderPaymentStatus.UNPAID "
            + "and o.status in (com.morningleaf.mvc.entity.OrderStatus.PENDING, com.morningleaf.mvc.entity.OrderStatus.AWAITING_APPROVAL)")
    List<Order> findExpiredUnpaid(@Param("now") LocalDateTime now);

    /** Capacity used in a slot on a date (BR07/BR11): orders still active. */
    @Query("select count(o) from Order o where o.slot = :slot and o.pickupDate = :day and o.status in :statuses")
    long countOrdersInSlot(@Param("slot") PickupSlot slot, @Param("day") LocalDate day, @Param("statuses") Collection<OrderStatus> statuses);

    @Query("select coalesce(sum(o.totalQuantity), 0) from Order o where o.slot = :slot and o.pickupDate = :day and o.status in :statuses")
    long sumItemsInSlot(@Param("slot") PickupSlot slot, @Param("day") LocalDate day, @Param("statuses") Collection<OrderStatus> statuses);

    /** Portions of one menu item already ordered at a branch on a date, from single items and combos (daily quota S7). */
    @Query("select coalesce(sum(oi.quantity), 0) from OrderItem oi where oi.menuItem = :item and oi.order.branch = :branch "
            + "and oi.order.pickupDate = :day and oi.order.status in :statuses")
    long sumItemOrdered(@Param("item") MenuItem item, @Param("branch") Branch branch, @Param("day") LocalDate day,
                        @Param("statuses") Collection<OrderStatus> statuses);

    @Query("select coalesce(sum(oc.quantity * ci.quantity), 0) from OrderCombo oc join oc.combo.items ci where ci.menuItem = :item "
            + "and oc.order.branch = :branch and oc.order.pickupDate = :day and oc.order.status in :statuses")
    long sumItemOrderedViaCombos(@Param("item") MenuItem item, @Param("branch") Branch branch, @Param("day") LocalDate day,
                                 @Param("statuses") Collection<OrderStatus> statuses);
}
