package com.morningleaf.mvc.service.impl.order;

import com.morningleaf.mvc.dto.inventory.response.IngredientNeedDTO;
import com.morningleaf.mvc.dto.order.response.KitchenRowDTO;
import com.morningleaf.mvc.dto.order.response.KitchenSlotDTO;
import com.morningleaf.mvc.entity.account.Account;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.BranchStatus;
import com.morningleaf.mvc.entity.branch.PickupSlot;
import com.morningleaf.mvc.entity.menu.ComboDish;
import com.morningleaf.mvc.entity.menu.Dish;
import com.morningleaf.mvc.entity.order.*;
import com.morningleaf.mvc.exception.BusinessException;
import com.morningleaf.mvc.exception.NotFoundException;
import com.morningleaf.mvc.repository.branch.PickupSlotRepository;
import com.morningleaf.mvc.repository.menu.DishRepository;
import com.morningleaf.mvc.repository.order.KitchenProgressRepository;
import com.morningleaf.mvc.repository.order.OrderRepository;
import com.morningleaf.mvc.service.inventory.StockService;
import com.morningleaf.mvc.service.order.KitchenService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class KitchenServiceImpl implements KitchenService {
    /** Orders the kitchen does not see: staff has not pressed "Start preparing" yet, or closed before cooking. */
    private static final Set<OrderStatus> NOT_COOKED = EnumSet.of(
            OrderStatus.AWAITING_APPROVAL,
            OrderStatus.PENDING,
            OrderStatus.CONFIRMED,
            OrderStatus.CANCELLED,
            OrderStatus.REJECTED,
            OrderStatus.EXPIRED);

    private final OrderRepository orderRepository;
    private final KitchenProgressRepository kitchenProgressRepository;
    private final PickupSlotRepository slotRepository;
    private final DishRepository dishRepository;
    private final StockService stockService;

    public KitchenServiceImpl(OrderRepository orderRepository,
                              KitchenProgressRepository kitchenProgressRepository,
                              PickupSlotRepository slotRepository,
                              DishRepository dishRepository,
                              StockService stockService) {
        this.orderRepository = orderRepository;
        this.kitchenProgressRepository = kitchenProgressRepository;
        this.slotRepository = slotRepository;
        this.dishRepository = dishRepository;
        this.stockService = stockService;
    }

    @Override
    public Map<LocalDate, List<KitchenSlotDTO>> findBoards(Branch branch) {
        LocalDate today = LocalDate.now();
        Set<LocalDate> days = new LinkedHashSet<>();
        days.add(today);
        days.addAll(orderRepository.findPickupDatesFrom(branch, today, OrderStatus.PREPARING));

        Map<LocalDate, List<KitchenSlotDTO>> boards = new LinkedHashMap<>();
        for (LocalDate day : days) {
            List<KitchenSlotDTO> slots = findBoard(branch, day);
            if (!slots.isEmpty()) {
                boards.put(day, slots);
            }
        }
        return boards;
    }

    @Override
    public List<KitchenSlotDTO> findBoard(Branch branch, LocalDate day) {
        Map<Integer, KitchenSlotDTO> slots = new LinkedHashMap<>();
        Map<String, KitchenRowDTO> rows = new HashMap<>();
        countNeeded(branch, day, slots, rows);

        for (KitchenProgress progress : kitchenProgressRepository.findByBranchAndWorkDate(branch, day)) {
            String key = rowKey(progress.getSlot(), progress.getDish());
            boolean onBoard = rows.containsKey(key);
            if (!onBoard && progress.getDoneQuantity() == 0) {
                continue; // nothing ordered and nothing made: no row to show
            }
            KitchenRowDTO row = findOrAddRow(slots, rows, progress.getSlot(), progress.getDish());
            row.setDone(progress.getDoneQuantity());
            row.setCanUndo(progress.getPreviousDone() != null);
        }
        return new ArrayList<>(slots.values());
    }

    @Override
    public List<IngredientNeedDTO> findIngredientNeeds(Branch branch) {
        // Orders from "Preparing" on have already taken their ingredients out of the stock (ORDER_USE).
        // Only confirmed orders still need them, so only those are compared with the stock.
        Map<Dish, Integer> portions = new LinkedHashMap<>();
        for (LocalDate day : orderRepository.findPickupDatesFrom(branch, LocalDate.now(), OrderStatus.CONFIRMED)) {
            for (Order order : orderRepository.findByBranchAndPickupDateOrderBySlotStartTimeAscOrderIdAsc(branch, day)) {
                if (order.getStatus() == OrderStatus.CONFIRMED) {
                    stockService.addOrderPortions(order, portions);
                }
            }
        }
        return stockService.findIngredientNeeds(branch, portions);
    }

    @Override
    @Transactional
    public void markDone(Account staff, LocalDate day, Integer slotId, Integer dishId) {
        Branch branch = requireOpenBranch(staff);
        PickupSlot slot = findSlot(branch, slotId);
        Dish dish = findDish(dishId);
        requireNotPast(day);

        // Count again on the server: orders may have come in since the page was loaded.
        int needed = countNeededFor(branch, day, slot, dish);
        if (needed == 0) {
            throw new BusinessException(dish.getDishName() + " hiện không có phần nào cần làm.");
        }

        KitchenProgress progress = lockProgress(branch, day, slot, dish);
        if (progress.getDoneQuantity() >= needed) {
            throw new BusinessException(dish.getDishName() + " đã làm đủ " + needed + " phần.");
        }

        progress.setPreviousDone(progress.getDoneQuantity());
        progress.setDoneQuantity(needed);
        progress.setUpdatedBy(staff);
        progress.setUpdatedAt(LocalDateTime.now());
        kitchenProgressRepository.save(progress);
    }

    @Override
    @Transactional
    public void undoDone(Account staff, LocalDate day, Integer slotId, Integer dishId) {
        Branch branch = requireOpenBranch(staff);
        PickupSlot slot = findSlot(branch, slotId);
        Dish dish = findDish(dishId);
        requireNotPast(day);

        Optional<KitchenProgress> found = kitchenProgressRepository.findForUpdate(branch, day, slot, dish);
        if (found.isEmpty()) {
            throw new BusinessException("Không có thao tác nào để hoàn tác.");
        }
        KitchenProgress progress = found.get();
        if (progress.getPreviousDone() == null) {
            throw new BusinessException("Không có thao tác nào để hoàn tác.");
        }

        progress.setDoneQuantity(progress.getPreviousDone());
        progress.setPreviousDone(null);
        progress.setUpdatedBy(staff);
        progress.setUpdatedAt(LocalDateTime.now());
        kitchenProgressRepository.save(progress);
    }

    @Override
    public int findDoneQuantity(Branch branch, LocalDate day, PickupSlot slot, Dish dish) {
        Optional<KitchenProgress> found = kitchenProgressRepository.findByBranchAndWorkDateAndSlotAndDish(branch, day, slot, dish);
        if (found.isEmpty()) {
            return 0;
        }
        return found.get().getDoneQuantity();
    }

    /** Adds every dish of the day's cooked orders to the board. A combo adds each dish inside it. */
    private void countNeeded(Branch branch, LocalDate day,
                             Map<Integer, KitchenSlotDTO> slots, Map<String, KitchenRowDTO> rows) {
        for (Order order : orderRepository.findByBranchAndPickupDateOrderBySlotStartTimeAscOrderIdAsc(branch, day)) {
            if (NOT_COOKED.contains(order.getStatus())) {
                continue;
            }
            for (OrderDish line : order.getDishes()) {
                KitchenRowDTO row = findOrAddRow(slots, rows, order.getSlot(), line.getDish());
                row.addNeeded(line.getQuantity());
            }
            // shortcut: uses the combo's dishes as they are now, not at order time; snapshot them if combos get edited mid-day
            for (OrderCombo line : order.getCombos()) {
                for (ComboDish item : line.getCombo().getItems()) {
                    KitchenRowDTO row = findOrAddRow(slots, rows, order.getSlot(), item.getDish());
                    row.addNeeded(item.getQuantity() * line.getQuantity());
                }
            }
        }
    }

    private int countNeededFor(Branch branch, LocalDate day, PickupSlot slot, Dish dish) {
        Map<Integer, KitchenSlotDTO> slots = new LinkedHashMap<>();
        Map<String, KitchenRowDTO> rows = new HashMap<>();
        countNeeded(branch, day, slots, rows);

        KitchenRowDTO row = rows.get(rowKey(slot, dish));
        if (row == null) {
            return 0;
        }
        return row.getNeeded();
    }

    private KitchenRowDTO findOrAddRow(Map<Integer, KitchenSlotDTO> slots, Map<String, KitchenRowDTO> rows,
                                       PickupSlot slot, Dish dish) {
        String key = rowKey(slot, dish);
        KitchenRowDTO row = rows.get(key);
        if (row != null) {
            return row;
        }

        KitchenSlotDTO slotRow = slots.get(slot.getSlotId());
        if (slotRow == null) {
            slotRow = new KitchenSlotDTO(slot.getLabel());
            slots.put(slot.getSlotId(), slotRow);
        }
        row = new KitchenRowDTO(slot.getSlotId(), dish.getDishId(), dish.getDishName());
        slotRow.getRows().add(row);
        rows.put(key, row);
        return row;
    }

    private String rowKey(PickupSlot slot, Dish dish) {
        return slot.getSlotId() + "-" + dish.getDishId();
    }

    /** The locked progress row, or a new 0 row when the kitchen has not made this dish yet. */
    private KitchenProgress lockProgress(Branch branch, LocalDate day, PickupSlot slot, Dish dish) {
        Optional<KitchenProgress> found = kitchenProgressRepository.findForUpdate(branch, day, slot, dish);
        if (found.isPresent()) {
            return found.get();
        }

        KitchenProgress progress = new KitchenProgress();
        progress.setBranch(branch);
        progress.setSlot(slot);
        progress.setDish(dish);
        progress.setWorkDate(day);
        return progress;
    }

    private void requireNotPast(LocalDate day) {
        if (day.isBefore(LocalDate.now())) {
            throw new BusinessException("Không thể cập nhật món của ngày đã qua.");
        }
    }

    private Branch requireOpenBranch(Account staff) {
        Branch branch = staff.getBranch();
        if (branch == null) {
            throw new BusinessException("Bạn chưa được phân công vào chi nhánh nào.");
        }
        if (branch.getStatus() == BranchStatus.CLOSED) {
            throw new BusinessException("Chi nhánh này đã đóng cửa.");
        }
        return branch;
    }

    /** Only a slot of the staff's own branch. */
    private PickupSlot findSlot(Branch branch, Integer slotId) {
        Optional<PickupSlot> found = Optional.empty();
        if (slotId != null) {
            found = slotRepository.findById(slotId);
        }
        if (found.isEmpty()) {
            throw new NotFoundException("Không tìm thấy khung giờ.");
        }
        PickupSlot slot = found.get();
        if (!slot.getBranch().getBranchId().equals(branch.getBranchId())) {
            throw new NotFoundException("Không tìm thấy khung giờ.");
        }
        return slot;
    }

    private Dish findDish(Integer dishId) {
        Optional<Dish> found = Optional.empty();
        if (dishId != null) {
            found = dishRepository.findById(dishId);
        }
        if (found.isEmpty()) {
            throw new NotFoundException("Không tìm thấy món.");
        }
        return found.get();
    }
}
