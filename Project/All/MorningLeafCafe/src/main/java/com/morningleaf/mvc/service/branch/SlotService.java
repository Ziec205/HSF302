package com.morningleaf.mvc.service.branch;

import com.morningleaf.mvc.dto.branch.request.SlotDTO;
import com.morningleaf.mvc.dto.branch.response.SlotView;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.PickupSlot;
import com.morningleaf.mvc.entity.order.OrderType;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Pickup slots of a branch and their capacity (F-BM03, BR10-BR12). */
public interface SlotService {

    List<PickupSlot> findByBranch(Branch branch);

    PickupSlot getById(Integer id);

    PickupSlot save(Branch branch, SlotDTO dto);

    void toggleActive(Branch branch, Integer slotId);

    void delete(Branch branch, Integer slotId);

    SlotDTO toDto(PickupSlot slot);

    /** Slots of a branch on a date with remaining capacity, for an order of the given size and type. */
    List<SlotView> slotsFor(Branch branch, LocalDate day, int quantity, OrderType type);

    LocalDateTime slotStart(PickupSlot slot, LocalDate day);

    /** Every slot of a branch (active or not) with the orders and items booked on a date, for the manager page. */
    List<SlotView> usageOn(Branch branch, LocalDate day);
}
