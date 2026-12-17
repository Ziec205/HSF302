package com.morningleaf.mvc.repository.order;

import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.PickupSlot;
import com.morningleaf.mvc.entity.menu.Dish;
import com.morningleaf.mvc.entity.order.KitchenProgress;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface KitchenProgressRepository extends JpaRepository<KitchenProgress, Integer> {
    List<KitchenProgress> findByBranchAndWorkDate(Branch branch, LocalDate workDate);

    Optional<KitchenProgress> findByBranchAndWorkDateAndSlotAndDish(Branch branch, LocalDate workDate, PickupSlot slot, Dish dish);

    /** Same row, locked: two staff clicking at the same time wait for each other. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select kp from KitchenProgress kp where kp.branch = :branch and kp.workDate = :workDate"
            + " and kp.slot = :slot and kp.dish = :dish")
    Optional<KitchenProgress> findForUpdate(@Param("branch") Branch branch, @Param("workDate") LocalDate workDate,
                                            @Param("slot") PickupSlot slot, @Param("dish") Dish dish);
}
