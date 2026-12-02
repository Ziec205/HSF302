package com.morningleaf.mvc.repository;

import com.morningleaf.mvc.entity.*;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PickupSlotRepository extends JpaRepository<PickupSlot, Integer> {

    List<PickupSlot> findByBranchOrderByStartTimeAsc(Branch branch);

    List<PickupSlot> findByBranchAndActiveTrueOrderByStartTimeAsc(Branch branch);

    /** Locks the slot row so two checkouts cannot both take the last capacity (race condition F). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from PickupSlot s where s.slotId = :id")
    Optional<PickupSlot> findByIdForUpdate(@Param("id") Integer id);
}
