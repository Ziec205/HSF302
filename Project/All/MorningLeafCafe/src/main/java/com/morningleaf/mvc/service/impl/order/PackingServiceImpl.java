package com.morningleaf.mvc.service.impl.order;

import com.morningleaf.mvc.dto.order.response.PackingDishDTO;
import com.morningleaf.mvc.dto.order.response.PackingLineDTO;
import com.morningleaf.mvc.dto.order.response.PackingOrderDTO;
import com.morningleaf.mvc.dto.order.response.PackingSlotDTO;
import com.morningleaf.mvc.entity.branch.Branch;
import com.morningleaf.mvc.entity.branch.PickupSlot;
import com.morningleaf.mvc.entity.menu.ComboDish;
import com.morningleaf.mvc.entity.menu.Dish;
import com.morningleaf.mvc.entity.order.Order;
import com.morningleaf.mvc.entity.order.OrderCombo;
import com.morningleaf.mvc.entity.order.OrderDish;
import com.morningleaf.mvc.entity.order.OrderStatus;
import com.morningleaf.mvc.repository.order.OrderRepository;
import com.morningleaf.mvc.service.order.KitchenService;
import com.morningleaf.mvc.service.order.PackingService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class PackingServiceImpl implements PackingService {
    /** Orders the kitchen does not cook (same list as the kitchen board), so their dishes are not counted. */
    private static final Set<OrderStatus> NOT_COOKED = EnumSet.of(
            OrderStatus.AWAITING_APPROVAL,
            OrderStatus.PENDING,
            OrderStatus.CONFIRMED,
            OrderStatus.CANCELLED,
            OrderStatus.REJECTED,
            OrderStatus.EXPIRED);

    private final OrderRepository orderRepository;
    private final KitchenService kitchenService;

    public PackingServiceImpl(OrderRepository orderRepository, KitchenService kitchenService) {
        this.orderRepository = orderRepository;
        this.kitchenService = kitchenService;
    }

    @Override
    public List<PackingSlotDTO> findSlots(Branch branch) {
        // Same days as the kitchen board: today, then every later day with an order being prepared.
        LocalDate today = LocalDate.now();
        Set<LocalDate> days = new LinkedHashSet<>();
        days.add(today);
        days.addAll(orderRepository.findPickupDatesFrom(branch, today, OrderStatus.PREPARING));

        List<PackingSlotDTO> result = new ArrayList<>();
        for (LocalDate day : days) {
            result.addAll(findSlotsOfDay(branch, day));
        }
        return result;
    }

    @Override
    public boolean isReadyToPack(Branch branch, Integer orderId) {
        for (PackingSlotDTO slot : findSlots(branch)) {
            for (PackingOrderDTO card : slot.getOrders()) {
                if (card.getOrderId().equals(orderId)) {
                    return card.isReady();
                }
            }
        }
        return true;
    }

    private List<PackingSlotDTO> findSlotsOfDay(Branch branch, LocalDate day) {
        Map<Integer, PackingSlotDTO> slots = new LinkedHashMap<>();
        Map<Integer, PickupSlot> slotEntities = new LinkedHashMap<>();
        Map<String, PackingDishDTO> dishRows = new LinkedHashMap<>();
        Map<String, Dish> dishEntities = new LinkedHashMap<>();

        // Orders come sorted by slot start time, then order id.
        for (Order order : orderRepository.findByBranchAndPickupDateOrderBySlotStartTimeAscOrderIdAsc(branch, day)) {
            if (NOT_COOKED.contains(order.getStatus())) {
                continue;
            }
            PickupSlot slot = order.getSlot();
            PackingSlotDTO slotRow = slots.computeIfAbsent(slot.getSlotId(),
                    id -> new PackingSlotDTO(day, id, slot.getLabel()));
            slotEntities.put(slot.getSlotId(), slot);

            boolean beingPacked = order.getStatus() == OrderStatus.PREPARING;
            PackingOrderDTO card = toCard(order);
            if (beingPacked) {
                slotRow.getOrders().add(card);
            }
            // Count every dish: orders past "Preparing" have already taken their portions from the kitchen.
            for (PackingLineDTO line : card.getLines()) {
                String key = slot.getSlotId() + "-" + line.getDishId();
                PackingDishDTO dish = dishRows.get(key);
                if (dish == null) {
                    dish = new PackingDishDTO(line.getDishId(), line.getDishName());
                    dishRows.put(key, dish);
                    slotRow.getDishes().add(dish);
                }
                if (beingPacked) {
                    dish.addWaiting(line.getQuantity());
                } else {
                    dish.addPacked(line.getQuantity());
                }
            }
            for (OrderDish line : order.getDishes()) {
                dishEntities.put(slot.getSlotId() + "-" + line.getDish().getDishId(), line.getDish());
            }
            for (OrderCombo line : order.getCombos()) {
                for (ComboDish item : line.getCombo().getItems()) {
                    dishEntities.put(slot.getSlotId() + "-" + item.getDish().getDishId(), item.getDish());
                }
            }
        }

        // Portions the kitchen marked as made (Phuc's kitchen board).
        for (Map.Entry<String, PackingDishDTO> entry : dishRows.entrySet()) {
            Integer slotId = Integer.valueOf(entry.getKey().substring(0, entry.getKey().indexOf('-')));
            int done = kitchenService.findDoneQuantity(branch, day, slotEntities.get(slotId), dishEntities.get(entry.getKey()));
            entry.getValue().setDone(done);
        }

        // Hand the made portions to the orders in turn (oldest order first): a dish can be ticked only once it is made.
        for (PackingSlotDTO slotRow : slots.values()) {
            Map<Integer, Integer> left = new HashMap<>();
            for (PackingDishDTO dish : slotRow.getDishes()) {
                left.put(dish.getDishId(), dish.getAvailable());
            }
            for (PackingOrderDTO card : slotRow.getOrders()) {
                for (PackingLineDTO line : card.getLines()) {
                    int portions = left.getOrDefault(line.getDishId(), 0);
                    if (portions >= line.getQuantity()) {
                        line.setReady(true);
                        left.put(line.getDishId(), portions - line.getQuantity());
                    }
                }
            }
        }

        // A slot whose orders are all packed has nothing left to show.
        List<PackingSlotDTO> result = new ArrayList<>();
        for (PackingSlotDTO slotRow : slots.values()) {
            if (!slotRow.getOrders().isEmpty()) {
                result.add(slotRow);
            }
        }
        return result;
    }

    /** The order's dishes: single dishes first, then the dishes inside each combo. */
    private static PackingOrderDTO toCard(Order order) {
        PackingOrderDTO card = new PackingOrderDTO(order.getOrderId(), order.getCode(), order.isDelivery(),
                order.getDisplayCustomerName(), order.getNote());
        for (OrderDish line : order.getDishes()) {
            card.getLines().add(new PackingLineDTO(line.getDish().getDishId(), line.getDish().getDishName(),
                    line.getQuantity(), null));
        }
        for (OrderCombo line : order.getCombos()) {
            for (ComboDish item : line.getCombo().getItems()) {
                card.getLines().add(new PackingLineDTO(item.getDish().getDishId(), item.getDish().getDishName(),
                        item.getQuantity() * line.getQuantity(), line.getCombo().getComboName()));
            }
        }
        return card;
    }
}
