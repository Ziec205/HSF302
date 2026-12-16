package com.morningleaf.mvc.service.impl.branch;

import com.morningleaf.mvc.config.AppSettings;
import com.morningleaf.mvc.dto.branch.request.SlotDTO;
import com.morningleaf.mvc.dto.branch.response.SlotView;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.BranchStatus;
import com.morningleaf.mvc.entity.branch.PickupSlot;
import com.morningleaf.mvc.entity.order.OrderStatus;
import com.morningleaf.mvc.entity.order.OrderType;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.repository.branch.PickupSlotRepository;
import com.morningleaf.mvc.repository.order.OrderRepository;
import com.morningleaf.mvc.service.branch.SlotService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Pickup slots of a branch and their capacity (F-BM03, BR10, BR11, BR12, BR29). */
@Service
@Transactional(readOnly = true)
public class SlotServiceImpl implements SlotService {

    private final PickupSlotRepository slotRepository;
    private final OrderRepository orderRepository;
    private final AppSettings settings;

    public SlotServiceImpl(PickupSlotRepository slotRepository, OrderRepository orderRepository,
                           AppSettings settings) {
        this.slotRepository = slotRepository;
        this.orderRepository = orderRepository;
        this.settings = settings;
    }

    @Override
    public List<PickupSlot> findByBranch(Branch branch) {
        if (branch == null) {
            return List.of();
        }
        return slotRepository.findByBranchOrderByStartTimeAsc(branch);
    }

    @Override
    public PickupSlot getById(Integer id) {
        if (id == null) {
            throw new NotFoundException("Pickup slot not found");
        }
        return slotRepository.findById(id).orElseThrow(() -> new NotFoundException("Pickup slot not found"));
    }

    @Override
    @Transactional
    public PickupSlot save(Branch branch, SlotDTO dto) {
        if (branch == null) {
            throw new BusinessException("You are not assigned to a branch");
        }
        if (branch.getStatus() == BranchStatus.CLOSED) {
            throw new BusinessException("Slots of a permanently closed branch cannot be changed");
        }
        if (dto == null || dto.getStartTime() == null || dto.getEndTime() == null) {
            throw new BusinessException("Start time and end time are required");
        }
        if (!dto.getEndTime().isAfter(dto.getStartTime())) {
            throw new BusinessException("End time must be after start time");
        }
        if (dto.getMaxItems() < 1 || dto.getMaxOrders() < 1) {
            throw new BusinessException("Max items and max orders must be at least 1");
        }
        if (dto.getStartTime().isBefore(branch.getOpenTime()) || dto.getEndTime().isAfter(branch.getCloseTime())) {
            throw new BusinessException("The slot must be within the branch opening hours (" + branch.getHoursLabel() + ")");
        }

        PickupSlot slot = dto.getSlotId() == null ? new PickupSlot() : getOwned(branch, dto.getSlotId());

        // Two slots of one branch may touch (08:00-08:30 and 08:30-09:00) but must not overlap.
        for (PickupSlot other : slotRepository.findByBranchOrderByStartTimeAsc(branch)) {
            if (Objects.equals(other.getSlotId(), slot.getSlotId())) {
                continue;
            }
            boolean overlaps = dto.getStartTime().isBefore(other.getEndTime())
                    && other.getStartTime().isBefore(dto.getEndTime());
            if (overlaps) {
                throw new BusinessException("The slot overlaps another slot of this branch (" + other.getLabel() + ")");
            }
        }

        slot.setBranch(branch);
        slot.setStartTime(dto.getStartTime());
        slot.setEndTime(dto.getEndTime());
        slot.setMaxItems(dto.getMaxItems());
        slot.setMaxOrders(dto.getMaxOrders());
        slot.setActive(dto.isActive());
        return slotRepository.save(slot);
    }

    @Override
    @Transactional
    public void toggleActive(Branch branch, Integer slotId) {
        PickupSlot slot = getOwned(branch, slotId);
        slot.setActive(!slot.isActive());
    }

    @Override
    @Transactional
    public void delete(Branch branch, Integer slotId) {
        PickupSlot slot = getOwned(branch, slotId);
        if (orderRepository.existsBySlot(slot)) {
            throw new BusinessException("This slot already has orders, so it cannot be deleted. Deactivate it instead.");
        }
        slotRepository.delete(slot);
    }

    @Override
    public SlotDTO toDto(PickupSlot slot) {
        SlotDTO dto = new SlotDTO();
        dto.setSlotId(slot.getSlotId());
        dto.setStartTime(slot.getStartTime());
        dto.setEndTime(slot.getEndTime());
        dto.setMaxItems(slot.getMaxItems());
        dto.setMaxOrders(slot.getMaxOrders());
        dto.setActive(slot.isActive());
        return dto;
    }

    @Override
    public List<SlotView> slotsFor(Branch branch, LocalDate day, int quantity, OrderType type) {
        if (branch == null || day == null) {
            return List.of();
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();
        int needed = Math.max(quantity, 1);
        boolean bulk = type == OrderType.BULK;

        List<SlotView> views = new ArrayList<>();
        for (PickupSlot slot : slotRepository.findByBranchAndActiveTrueOrderByStartTimeAsc(branch)) {
            long usedItems = orderRepository.sumItemsInSlot(slot, day, OrderStatus.ACTIVE);
            long usedOrders = orderRepository.countOrdersInSlot(slot, day, OrderStatus.ACTIVE);
            LocalDateTime start = slotStart(slot, day);

            String reason = null;
            if (!branch.isOpen()) {
                reason = "Branch is not taking orders";
            } else if (day.isBefore(today)) {
                reason = "This date has passed";
            } else if (day.isAfter(today.plusDays(settings.getMaxDaysAhead()))) {
                reason = "Orders can be placed at most " + settings.getMaxDaysAhead() + " days ahead";
            } else if (bulk && start.isBefore(now.plusHours(settings.getBulkMinHoursAhead()))) {
                reason = "Bulk orders need " + settings.getBulkMinHoursAhead() + " hours notice";
            } else if (!bulk && start.isBefore(now.plusMinutes(settings.getMinMinutesBeforeSlot()))) {
                reason = "Too late: order at least " + settings.getMinMinutesBeforeSlot() + " minutes before the slot";
            } else if (usedOrders >= slot.getMaxOrders()) {
                reason = "Slot is full";
            } else if (usedItems + needed > slot.getMaxItems()) {
                long left = Math.max(0, slot.getMaxItems() - usedItems);
                reason = left == 0 ? "Slot is full" : "Only " + left + " items left in this slot";
            }
            views.add(new SlotView(slot, usedItems, usedOrders, reason == null, reason));
        }
        return views;
    }

    @Override
    public LocalDateTime slotStart(PickupSlot slot, LocalDate day) {
        return LocalDateTime.of(day, slot.getStartTime());
    }

    @Override
    public List<SlotView> usageOn(Branch branch, LocalDate day) {
        if (branch == null || day == null) {
            return List.of();
        }
        List<SlotView> views = new ArrayList<>();
        for (PickupSlot slot : slotRepository.findByBranchOrderByStartTimeAsc(branch)) {
            long usedItems = orderRepository.sumItemsInSlot(slot, day, OrderStatus.ACTIVE);
            long usedOrders = orderRepository.countOrdersInSlot(slot, day, OrderStatus.ACTIVE);
            views.add(new SlotView(slot, usedItems, usedOrders, slot.isActive(), slot.isActive() ? null : "Inactive"));
        }
        return views;
    }

    /** The slot, only if it belongs to the given branch: a manager cannot touch another branch's slots. */
    private PickupSlot getOwned(Branch branch, Integer slotId) {
        PickupSlot slot = getById(slotId);
        if (branch == null || !Objects.equals(slot.getBranch().getBranchId(), branch.getBranchId())) {
            throw new NotFoundException("Pickup slot not found");
        }
        return slot;
    }
}
