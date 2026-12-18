package com.morningleaf.mvc.service.impl.order;

import com.morningleaf.mvc.dto.order.response.KitchenRowDTO;
import com.morningleaf.mvc.dto.order.response.KitchenSlotDTO;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.PickupSlot;
import com.morningleaf.mvc.entity.menu.Combo;
import com.morningleaf.mvc.entity.menu.ComboDish;
import com.morningleaf.mvc.entity.menu.Dish;
import com.morningleaf.mvc.entity.order.*;
import com.morningleaf.mvc.repository.branch.PickupSlotRepository;
import com.morningleaf.mvc.repository.menu.DishRepository;
import com.morningleaf.mvc.repository.order.KitchenProgressRepository;
import com.morningleaf.mvc.repository.order.OrderRepository;
import com.morningleaf.mvc.service.inventory.StockService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/** Kitchen board: how the portions of today's orders are added up. */
class KitchenServiceImplTest {
    private OrderRepository orderRepository;
    private KitchenProgressRepository kitchenProgressRepository;
    private KitchenServiceImpl kitchenService;

    private Branch branch;
    private PickupSlot slot7;
    private PickupSlot slot8;
    private Dish coffee;
    private Dish bread;
    private Dish bacXiu;

    private List<Order> todayOrders;
    private List<KitchenProgress> todayProgress;

    @BeforeEach
    void setUp() {
        orderRepository = Mockito.mock(OrderRepository.class);
        kitchenProgressRepository = Mockito.mock(KitchenProgressRepository.class);
        kitchenService = new KitchenServiceImpl(orderRepository, kitchenProgressRepository,
                Mockito.mock(PickupSlotRepository.class), Mockito.mock(DishRepository.class),
                Mockito.mock(StockService.class));

        branch = new Branch();
        branch.setBranchId(1);
        slot7 = slot(1, 7);
        slot8 = slot(2, 8);
        coffee = dish(1, "Cà phê");
        bread = dish(2, "Bánh mì");
        bacXiu = dish(3, "Bạc xỉu");

        todayOrders = new ArrayList<>();
        todayProgress = new ArrayList<>();
        when(orderRepository.findByBranchAndPickupDateOrderBySlotStartTimeAscOrderIdAsc(eq(branch), any(LocalDate.class)))
                .thenReturn(todayOrders);
        when(kitchenProgressRepository.findByBranchAndWorkDate(eq(branch), any(LocalDate.class)))
                .thenReturn(todayProgress);
    }

    @Test
    void addsUpTheSameDishFromDifferentOrders() {
        // The example of the task: coffee + bread, bread + bac xiu, bac xiu + bread
        Order first = order(OrderStatus.PREPARING, slot7);
        addDish(first, coffee, 1);
        addDish(first, bread, 1);
        Order second = order(OrderStatus.PREPARING, slot7);
        addDish(second, bread, 1);
        addDish(second, bacXiu, 1);
        Order third = order(OrderStatus.READY, slot7);
        addDish(third, bacXiu, 1);
        addDish(third, bread, 1);

        List<KitchenSlotDTO> board = kitchenService.findBoard(branch);

        assertEquals(1, board.size());
        assertEquals(3, findRow(board, bread).getNeeded());
        assertEquals(2, findRow(board, bacXiu).getNeeded());
        assertEquals(1, findRow(board, coffee).getNeeded());
    }

    @Test
    void skipsOrdersTheKitchenDoesNotCook() {
        addDish(order(OrderStatus.AWAITING_APPROVAL, slot7), bread, 1);
        addDish(order(OrderStatus.PENDING, slot7), bread, 1);
        addDish(order(OrderStatus.CANCELLED, slot7), bread, 1);
        addDish(order(OrderStatus.REJECTED, slot7), bread, 1);
        addDish(order(OrderStatus.EXPIRED, slot7), bread, 1);
        addDish(order(OrderStatus.CONFIRMED, slot7), bread, 1); // staff has not started it yet
        addDish(order(OrderStatus.PREPARING, slot7), bread, 2);

        List<KitchenSlotDTO> board = kitchenService.findBoard(branch);

        assertEquals(2, findRow(board, bread).getNeeded());
    }

    @Test
    void splitsAComboIntoItsDishes() {
        Combo breakfast = new Combo();
        addComboItem(breakfast, bread, 1);
        addComboItem(breakfast, coffee, 2);

        Order order = order(OrderStatus.PREPARING, slot7);
        addCombo(order, breakfast, 2);
        addDish(order, bread, 1);

        List<KitchenSlotDTO> board = kitchenService.findBoard(branch);

        assertEquals(3, findRow(board, bread).getNeeded());  // 1 x 2 combos + 1 on its own
        assertEquals(4, findRow(board, coffee).getNeeded()); // 2 x 2 combos
    }

    @Test
    void keepsEachPickupSlotApart() {
        addDish(order(OrderStatus.PREPARING, slot7), bread, 2);
        addDish(order(OrderStatus.PREPARING, slot8), bread, 5);

        List<KitchenSlotDTO> board = kitchenService.findBoard(branch);

        assertEquals(2, board.size());
        assertEquals(2, board.get(0).getRows().get(0).getNeeded());
        assertEquals(5, board.get(1).getRows().get(0).getNeeded());
    }

    @Test
    void showsWhatIsLeftAfterNewOrdersComeIn() {
        addDish(order(OrderStatus.PREPARING, slot7), bread, 5);
        todayProgress.add(progress(slot7, bread, 3, 0));

        KitchenRowDTO row = findRow(kitchenService.findBoard(branch), bread);

        assertEquals(5, row.getNeeded());
        assertEquals(3, row.getDone());
        assertEquals(2, row.getRemaining());
        assertFalse(row.isFinished());
        assertTrue(row.isCanUndo());
    }

    @Test
    void showsExtraWhenAnOrderIsCancelledAfterCooking() {
        addDish(order(OrderStatus.PREPARING, slot7), bread, 2);
        todayProgress.add(progress(slot7, bread, 3, null));

        KitchenRowDTO row = findRow(kitchenService.findBoard(branch), bread);

        assertTrue(row.isFinished());
        assertEquals(1, row.getExtra());
        assertEquals(0, row.getRemaining());
        assertFalse(row.isCanUndo());
    }

    @Test
    void emptyBoardWhenNoOrders() {
        assertTrue(kitchenService.findBoard(branch).isEmpty());
    }

    // ---------------------------------------------------------------- helpers

    private KitchenRowDTO findRow(List<KitchenSlotDTO> board, Dish dish) {
        for (KitchenSlotDTO slot : board) {
            for (KitchenRowDTO row : slot.getRows()) {
                if (row.getDishId().equals(dish.getDishId())) {
                    return row;
                }
            }
        }
        return fail("No row on the board for " + dish.getDishName());
    }

    private PickupSlot slot(int id, int hour) {
        PickupSlot slot = new PickupSlot();
        slot.setSlotId(id);
        slot.setBranch(branch);
        slot.setStartTime(LocalTime.of(hour, 0));
        slot.setEndTime(LocalTime.of(hour, 30));
        return slot;
    }

    private Dish dish(int id, String name) {
        Dish dish = new Dish();
        dish.setDishId(id);
        dish.setDishName(name);
        return dish;
    }

    private Order order(OrderStatus status, PickupSlot slot) {
        Order order = new Order();
        order.setOrderId(todayOrders.size() + 1);
        order.setBranch(branch);
        order.setSlot(slot);
        order.setStatus(status);
        todayOrders.add(order);
        return order;
    }

    private void addDish(Order order, Dish dish, int quantity) {
        OrderDish line = new OrderDish();
        line.setOrder(order);
        line.setDish(dish);
        line.setQuantity(quantity);
        order.getDishes().add(line);
    }

    private void addComboItem(Combo combo, Dish dish, int quantity) {
        ComboDish item = new ComboDish();
        item.setCombo(combo);
        item.setDish(dish);
        item.setQuantity(quantity);
        combo.getItems().add(item);
    }

    private void addCombo(Order order, Combo combo, int quantity) {
        OrderCombo line = new OrderCombo();
        line.setOrder(order);
        line.setCombo(combo);
        line.setQuantity(quantity);
        order.getCombos().add(line);
    }

    private KitchenProgress progress(PickupSlot slot, Dish dish, int done, Integer previousDone) {
        KitchenProgress progress = new KitchenProgress();
        progress.setBranch(branch);
        progress.setSlot(slot);
        progress.setDish(dish);
        progress.setDoneQuantity(done);
        progress.setPreviousDone(previousDone);
        return progress;
    }
}
